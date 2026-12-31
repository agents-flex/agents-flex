/*
 * Copyright (c) 2023-2026, Agents-Flex (fuhai999@gmail.com).
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 */
package com.agentsflex.agent;

import com.agentsflex.agent.loader.InMemoryAgentLoader;
import com.agentsflex.agent.store.AgentTurnStore;
import com.agentsflex.agent.store.InMemoryAgentTurnStore;
import com.agentsflex.agent.tool.ToolApprovalDecision;
import com.agentsflex.core.message.AiMessage;
import com.agentsflex.core.message.Message;
import com.agentsflex.core.message.ToolCall;
import com.agentsflex.core.message.ToolMessage;
import org.junit.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static com.agentsflex.agent.AgentScenarioTestSupport.tool;
import static com.agentsflex.agent.AgentScenarioTestSupport.toolCalls;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/** 验证审批、重试、Snapshot 与预算共同工作时的执行语义。 */
public class AgentResilienceScenarioTest {

    @Test
    public void shouldApproveFromAnotherRunnerAndExecuteSideEffectOnce() {
        AgentScenarioTestSupport.QueueChatModel model =
            new AgentScenarioTestSupport.QueueChatModel();
        AtomicInteger executions = new AtomicInteger();
        model.enqueue(prompt -> toolCalls(new ToolCall("payment-1", "payment", "{}")));
        model.enqueue(prompt -> new AiMessage("paid"));
        Agent agent = Agent.builder("durable-approval-agent")
            .chatModel(model)
            .tool(tool("payment", args -> executions.incrementAndGet()))
            .toolApprovalPolicy((turn, call, value) -> ToolApprovalDecision.REQUIRE_APPROVAL)
            .build();
        InMemoryAgentTurnStore store = new InMemoryAgentTurnStore();
        InMemoryAgentLoader registry = new InMemoryAgentLoader(agent);
        AgentRunner firstRunner = new AgentRunner(store, registry);
        AgentTurn waiting = firstRunner.run(agent, "pay");

        AgentRunner secondRunner = new AgentRunner(store, registry);
        AgentTurn completed = secondRunner.resume(waiting.getId(),
            AgentResumeCommand.approveTool("payment-1"));
        AgentTurn restoredAgain = firstRunner.runUntilBlocked(completed.getId());

        assertEquals(AgentTurnStatus.COMPLETED, restoredAgain.getStatus());
        assertEquals(1, executions.get());
        assertEquals(2, model.getCallCount());
    }

    @Test
    public void shouldPersistRejectedApprovalAndReturnToolMessageAcrossRunners() {
        AgentScenarioTestSupport.QueueChatModel model =
            new AgentScenarioTestSupport.QueueChatModel();
        AtomicInteger executions = new AtomicInteger();
        model.enqueue(prompt -> toolCalls(new ToolCall("delete-1", "delete", "{}")));
        model.enqueue(prompt -> {
            Message last = prompt.getMessages().get(prompt.getMessages().size() - 1);
            assertTrue(last instanceof ToolMessage);
            assertTrue(last.getTextContent().contains("tool_rejected"));
            return new AiMessage("kept");
        });
        Agent agent = Agent.builder("durable-rejection-agent")
            .chatModel(model)
            .tool(tool("delete", args -> executions.incrementAndGet()))
            .toolApprovalPolicy((turn, call, value) -> ToolApprovalDecision.REQUIRE_APPROVAL)
            .build();
        InMemoryAgentTurnStore store = new InMemoryAgentTurnStore();
        InMemoryAgentLoader registry = new InMemoryAgentLoader(agent);
        AgentTurn waiting = new AgentRunner(store, registry).run(agent, "delete");

        AgentTurn completed = new AgentRunner(store, registry).resume(waiting.getId(),
            AgentResumeCommand.rejectTool("delete-1", "protected resource"));

        assertEquals(AgentTurnStatus.COMPLETED, completed.getStatus());
        assertEquals("kept", completed.getFinalOutput());
        assertEquals(0, executions.get());
        assertEquals("protected resource",
            completed.getMetadata().get("toolRejectionReason.delete-1"));
    }

    @Test
    public void shouldExplicitlyRetrySamePendingToolWithoutRepeatingModelDecision() {
        AgentScenarioTestSupport.QueueChatModel model =
            new AgentScenarioTestSupport.QueueChatModel();
        AtomicInteger attempts = new AtomicInteger();
        model.enqueue(prompt -> toolCalls(new ToolCall("unstable-1", "unstable", "{}")));
        model.enqueue(prompt -> new AiMessage("recovered"));
        Agent agent = Agent.builder("tool-retry-agent")
            .chatModel(model)
            .tool(tool("unstable", args -> {
                if (attempts.incrementAndGet() == 1) {
                    throw new RuntimeException("temporary tool failure");
                }
                return "ok";
            }))
            .executionPolicy(AgentExecutionPolicy.builder()
                .retryPolicy(AgentRetryPolicy.builder()
                    .maxRetries(1)
                    .initialDelayMillis(0)
                    .maxDelayMillis(0)
                    .build())
                .build())
            .build();
        InMemoryAgentTurnStore store = new InMemoryAgentTurnStore();
        InMemoryAgentLoader loader = new InMemoryAgentLoader(agent);
        AgentRunner initialRunner = new AgentRunner(store, loader);

        AgentTurn scheduled = initialRunner.run(agent, "execute");
        assertEquals(AgentTurnStatus.RETRY_SCHEDULED, scheduled.getStatus());
        assertEquals(AgentTurnExecutionPoint.PROCESS_TOOLS, scheduled.getExecutionPoint());
        assertEquals(1, scheduled.getPendingToolCalls().size());
        assertEquals(1, model.getCallCount());

        // RETRY_SCHEDULED 只记录下一次可执行时间。业务调度器到期后，必须显式调用 Runner；
        // 使用共享 Store 的另一个 Runner 也能从原 ToolCall 继续，不会重新请求模型生成决策。
        AgentRunner retryRunner = new AgentRunner(store, loader);
        AgentTurn processed = retryRunner.resume(scheduled.getId(), AgentResumeCommand.retry());

        assertEquals(AgentTurnStatus.COMPLETED, processed.getStatus());
        assertEquals(2, attempts.get());
        assertEquals(2, model.getCallCount());
    }

    @Test
    public void shouldScheduleAndResumeRetriesUsingTheStoreClock() {
        AgentScenarioTestSupport.QueueChatModel model =
            new AgentScenarioTestSupport.QueueChatModel();
        model.enqueue(prompt -> {
            throw new RuntimeException("temporary model failure");
        });
        model.enqueue(prompt -> new AiMessage("recovered"));
        Agent agent = Agent.builder("retry-clock-agent")
            .chatModel(model)
            .executionPolicy(AgentExecutionPolicy.builder()
                .retryPolicy(AgentRetryPolicy.builder().maxRetries(1).initialDelayMillis(500).build())
                .build())
            .build();
        ClockedTurnStore store = new ClockedTurnStore();
        InMemoryAgentLoader loader = new InMemoryAgentLoader(agent);
        store.now = 1000L;
        AgentTurn scheduled = new AgentRunner(store, loader).run(agent, "execute");
        assertEquals(AgentTurnStatus.RETRY_SCHEDULED, scheduled.getStatus());
        assertEquals(1500L, scheduled.getNextRunnableAt());
        assertEquals(1500L, scheduled.getSuspension().getNextRunnableAt());

        AgentRunner retryRunner = new AgentRunner(store, loader);
        store.now = 1499L;
        assertThrows(IllegalStateException.class,
            () -> retryRunner.resume(scheduled.getId(), AgentResumeCommand.retry()));
        assertEquals(1, model.getCallCount());

        store.now = 1500L;
        AgentTurn completed = retryRunner.resume(scheduled.getId(), AgentResumeCommand.retry());
        assertEquals(AgentTurnStatus.COMPLETED, completed.getStatus());
        assertEquals(2, model.getCallCount());
    }

    @Test
    public void shouldLetTimeBudgetStopScheduledRetryBeforeSecondSideEffect() throws Exception {
        AgentScenarioTestSupport.QueueChatModel model =
            new AgentScenarioTestSupport.QueueChatModel();
        AtomicInteger attempts = new AtomicInteger();
        model.enqueue(prompt -> toolCalls(new ToolCall("slow-1", "slow", "{}")));
        Agent agent = Agent.builder("retry-budget-agent")
            .chatModel(model)
            .tool(tool("slow", args -> {
                attempts.incrementAndGet();
                throw new RuntimeException("temporary");
            }))
            .executionPolicy(AgentExecutionPolicy.builder()
                .retryPolicy(AgentRetryPolicy.builder()
                    .maxRetries(1)
                    .initialDelayMillis(5)
                    .maxDelayMillis(5)
                    .build())
                .budget(AgentBudget.builder().maxDurationMillis(100).build())
                .build())
            .build();
        InMemoryAgentTurnStore store = new InMemoryAgentTurnStore();
        AgentRunner runner = new AgentRunner(store, new InMemoryAgentLoader(agent));
        AgentTurn scheduled = runner.run(agent, "execute");
        assertEquals(AgentTurnStatus.RETRY_SCHEDULED, scheduled.getStatus());

        Thread.sleep(150);
        AgentTurn processed = runner.resume(scheduled.getId(), AgentResumeCommand.retry());

        assertEquals(AgentTurnStatus.BUDGET_EXCEEDED, processed.getStatus());
        assertTrue(processed.getBudgetExceededReason()
            .startsWith("maxDurationMillis (elapsed="));
        assertEquals(1, attempts.get());
    }

    @Test
    public void shouldStopTokenHeavyToolDecisionBeforeAnySideEffect() {
        AgentScenarioTestSupport.QueueChatModel model =
            new AgentScenarioTestSupport.QueueChatModel();
        AtomicInteger executions = new AtomicInteger();
        model.enqueue(prompt -> {
            AiMessage message = toolCalls(new ToolCall("expensive-1", "expensive", "{}"));
            message.setPromptTokens(8);
            message.setCompletionTokens(5);
            message.setTotalTokens(13);
            return message;
        });
        Agent agent = Agent.builder("token-tool-budget-agent")
            .chatModel(model)
            .tool(tool("expensive", args -> executions.incrementAndGet()))
            .executionPolicy(AgentExecutionPolicy.builder()
                .budget(AgentBudget.builder().maxTotalTokens(10).build())
                .build())
            .build();

        AgentTurn turn = new AgentRunner().run(agent, "execute");

        assertEquals(AgentTurnStatus.BUDGET_EXCEEDED, turn.getStatus());
        assertTrue(turn.getBudgetExceededReason()
            .startsWith("maxTotalTokens (used="));
        assertEquals(0, executions.get());
        assertEquals(13, turn.getTotalTokens());
    }

    private static final class ClockedTurnStore implements AgentTurnStore {
        private final InMemoryAgentTurnStore delegate = new InMemoryAgentTurnStore();
        private long now;

        @Override public long currentTimeMillis() { return now; }
        @Override public AgentTurnSnapshot load(String turnId) { return delegate.load(turnId); }
        @Override public AgentTurnSnapshot findActiveTurn(String conversationId) {
            return delegate.findActiveTurn(conversationId);
        }
        @Override public AgentTurnSnapshot save(AgentTurnSnapshot snapshot, long expectedVersion) {
            return delegate.save(snapshot, expectedVersion);
        }
        @Override public boolean requestCancellation(String turnId) {
            return delegate.requestCancellation(turnId);
        }
    }
}
