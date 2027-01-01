/*
 * Copyright (c) 2023-2026, Agents-Flex (fuhai999@gmail.com).
 */
package com.agentsflex.agent;

import com.agentsflex.agent.event.AgentEvent;
import com.agentsflex.agent.event.AgentEventType;
import com.agentsflex.agent.exception.AgentTurnVersionConflictException;
import com.agentsflex.agent.loader.InMemoryAgentLoader;
import com.agentsflex.agent.store.InMemoryAgentTurnStore;
import com.agentsflex.agent.tool.AgentToolContext;
import com.agentsflex.agent.tool.ToolApprovalDecision;
import com.agentsflex.agent.tool.ToolErrorStrategy;
import com.agentsflex.core.memory.DefaultChatMemory;
import com.agentsflex.core.message.AiMessage;
import com.agentsflex.core.message.Message;
import com.agentsflex.core.message.ToolCall;
import com.agentsflex.core.message.ToolMessage;
import com.agentsflex.core.model.chat.ChatContext;
import com.agentsflex.core.model.chat.ChatModel;
import com.agentsflex.core.model.chat.ChatOptions;
import com.agentsflex.core.model.chat.StreamResponseListener;
import com.agentsflex.core.model.chat.response.AiMessageResponse;
import com.agentsflex.core.model.client.StreamClient;
import com.agentsflex.core.model.client.StreamContext;
import com.agentsflex.core.prompt.Prompt;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static com.agentsflex.agent.AgentScenarioTestSupport.*;
import static org.junit.Assert.*;

/**
 * 流式失败、执行中取消、审批恢复和并发恢复边界测试。
 */
public class AgentExecutionBoundaryContractTest {

    @Test
    public void shouldPublishPartialDeltaBeforeStreamingFailure() {
        List<AgentEvent> events = new ArrayList<>();
        ChatModel model = new ChatModel() {
            @Override
            public AiMessageResponse chat(Prompt prompt, ChatOptions options) {
                throw new UnsupportedOperationException();
            }

            @Override
            public void chatStream(Prompt prompt, StreamResponseListener listener,
                                   ChatOptions options) {
                AiMessage delta = new AiMessage("partial");
                delta.setFinished(false);
                listener.onMessage(null, response(prompt, delta));
                listener.onError(null, new RuntimeException("stream interrupted"));
            }
        };
        AgentRunner runner = new AgentRunner().addEventListener(events::add);

        AgentTurn turn = runner.run(Agent.builder("partial-stream")
                .chatModel(model).build(), "input",
            AgentTurnOptions.builder().streaming(true).build());

        assertEquals(AgentTurnStatus.FAILED, turn.getStatus());
        assertTrue(turn.getError().getMessage().contains("stream interrupted"));
        assertTrue(hasEventWithContent(events, AgentEventType.MODEL_TEXT_DELTA,
            "partial"));
        assertEquals(1, countTerminalEvents(events));
    }

    @Test
    public void shouldPublishFinalContentWhenStreamHasNoIntermediateDelta() {
        List<AgentEvent> events = new ArrayList<>();
        ChatModel model = new ChatModel() {
            @Override
            public AiMessageResponse chat(Prompt prompt, ChatOptions options) {
                throw new UnsupportedOperationException();
            }

            @Override
            public void chatStream(Prompt prompt, StreamResponseListener listener,
                                   ChatOptions options) {
                AiMessage finalMessage = new AiMessage();
                finalMessage.setFinished(true);
                finalMessage.setFullContent("final-only");
                listener.onMessage(null, response(prompt, finalMessage));
                listener.onClose(null);
            }
        };
        AgentTurn turn = new AgentRunner().addEventListener(events::add).run(
            Agent.builder("final-only-stream").chatModel(model).build(), "input",
            AgentTurnOptions.builder().streaming(true).build());

        assertEquals(AgentTurnStatus.COMPLETED, turn.getStatus());
        assertTrue(hasEventWithContent(events, AgentEventType.MODEL_TEXT_DELTA,
            "final-only"));
    }

    /**
     * 流式正文必须逐字保留只包含空白的增量。Markdown 的代码围栏依赖换行位于行首，
     * 如果丢弃模型单独发送的换行 token，围栏就会粘到上一段文字后面，直到最终正文
     * 覆盖流式正文时才被渲染器识别。
     */
    @Test
    public void shouldPreserveWhitespaceOnlyTextDeltasForMarkdownFences() {
        List<AgentEvent> events = new ArrayList<>();
        String[] deltas = {"统计结果", "\n", "```echart", "\n", "{", "\n  ",
            "\"series\": []", "\n", "}", "\n", "```", "\n", "后续分析"};
        String expected = String.join("", deltas);
        ChatModel model = new ChatModel() {
            @Override
            public AiMessageResponse chat(Prompt prompt, ChatOptions options) {
                throw new UnsupportedOperationException();
            }

            @Override
            public void chatStream(Prompt prompt, StreamResponseListener listener,
                                   ChatOptions options) {
                for (String content : deltas) {
                    AiMessage delta = new AiMessage(content);
                    delta.setFinished(false);
                    listener.onMessage(null, response(prompt, delta));
                }
                AiMessage finalMessage = new AiMessage();
                finalMessage.setFinished(true);
                finalMessage.setFullContent(expected);
                listener.onMessage(null, response(prompt, finalMessage));
                listener.onClose(null);
            }
        };
        AgentTurn turn = new AgentRunner().addEventListener(events::add).run(
            Agent.builder("markdown-fence-stream").chatModel(model).build(), "input",
            AgentTurnOptions.builder().streaming(true).build());

        StringBuilder streamed = new StringBuilder();
        for (AgentEvent event : events) {
            if (event.getType() == AgentEventType.MODEL_TEXT_DELTA) {
                streamed.append(event.getData().get("content"));
            }
        }
        assertEquals(AgentTurnStatus.COMPLETED, turn.getStatus());
        assertEquals(expected, streamed.toString());
    }

    @Test
    public void shouldCancelAfterRunningToolReturnsWithoutCallingModelAgain() throws Exception {
        AgentScenarioTestSupport.QueueChatModel model =
            new AgentScenarioTestSupport.QueueChatModel();
        model.enqueue(prompt -> toolCalls(new ToolCall("slow-1", "slow", "{}")));
        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        Agent agent = Agent.builder("cooperative-cancel")
            .chatModel(model)
            .tool(tool("slow", args -> {
                entered.countDown();
                await(release);
                return "done";
            }))
            .build();
        AgentRunner runner = new AgentRunner(
            new InMemoryAgentTurnStore(), new InMemoryAgentLoader(agent));
        AgentTurn started = runner.start(agent, "input");
        ExecutorService executor = Executors.newSingleThreadExecutor();
        Future<AgentTurn> result = executor.submit(() -> runner.run(started));
        assertTrue(entered.await(5, TimeUnit.SECONDS));

        runner.requestCancellation(started.getId());
        release.countDown();
        AgentTurn cancelled = result.get(5, TimeUnit.SECONDS);
        executor.shutdownNow();

        assertEquals(AgentTurnStatus.CANCELLED, cancelled.getStatus());
        assertEquals(1, model.getCallCount());
    }

    @Test
    public void shouldStopStreamingRequestAndIgnoreLateDeltas() throws Exception {
        List<AgentEvent> events = new ArrayList<>();
        CountDownLatch opened = new CountDownLatch(1);
        CountDownLatch released = new CountDownLatch(1);
        CountDownLatch lateDeltaAttempted = new CountDownLatch(1);
        AtomicBoolean clientStopped = new AtomicBoolean();
        ChatModel model = new ChatModel() {
            @Override
            public AiMessageResponse chat(Prompt prompt, ChatOptions options) {
                throw new UnsupportedOperationException();
            }

            @Override
            public void chatStream(Prompt prompt, StreamResponseListener listener,
                                   ChatOptions options) {
                StreamClient client = new StreamClient() {
                    @Override
                    public void start(String url, java.util.Map<String, String> headers,
                                      String payload, com.agentsflex.core.model.client.StreamClientListener value,
                                      com.agentsflex.core.model.chat.BaseChatConfig config) {
                    }

                    @Override
                    public void stop() {
                        clientStopped.set(true);
                        released.countDown();
                    }
                };
                ChatContext context = new ChatContext();
                context.setPrompt(prompt);
                listener.onOpen(new StreamContext(this, context, client));
                opened.countDown();
                try {
                    released.await();
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
                // 服务端可能与取消请求并发发送最后一帧；取消标记生效后的迟到帧必须丢弃。
                lateDeltaAttempted.countDown();
                listener.onMessage(new StreamContext(this, context, client),
                    response(prompt, new AiMessage("late")));
                listener.onClose(new StreamContext(this, context, client));
            }
        };
        Agent agent = Agent.builder("stop-streaming").chatModel(model).build();
        InMemoryAgentLoader loader = new InMemoryAgentLoader(agent);
        AgentRunner runner = new AgentRunner(new InMemoryAgentTurnStore(), loader)
            .addEventListener(events::add);
        AgentTurn started = runner.start(agent, "stop now",
            AgentTurnOptions.builder().streaming(true).build());
        ExecutorService executor = Executors.newSingleThreadExecutor();
        Future<AgentTurn> result = executor.submit(() -> runner.run(started));
        assertTrue(opened.await(5, TimeUnit.SECONDS));

        AgentTurn stopped = runner.stopAndWait(started.getId(), 5000);
        assertTrue(lateDeltaAttempted.await(5, TimeUnit.SECONDS));
        AgentTurn completed = result.get(5, TimeUnit.SECONDS);
        executor.shutdownNow();

        assertTrue(clientStopped.get());
        assertEquals(AgentTurnStatus.CANCELLED, stopped.getStatus());
        assertEquals(AgentTurnStatus.CANCELLED, completed.getStatus());
        assertFalse(hasEventWithContent(events, AgentEventType.MODEL_TEXT_DELTA, "late"));
    }

    @Test
    public void shouldStopRunningToolAndCloseEveryPendingToolCall() throws Exception {
        AgentScenarioTestSupport.QueueChatModel model = new AgentScenarioTestSupport.QueueChatModel();
        model.enqueue(prompt -> toolCalls(
            new ToolCall("stop-1", "slow", "{}"),
            new ToolCall("stop-2", "slow", "{}")));
        CountDownLatch entered = new CountDownLatch(1);
        Agent agent = Agent.builder("stop-tool")
            .chatModel(model)
            .tool(tool("slow", args -> {
                entered.countDown();
                try {
                    Thread.sleep(30_000);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
                return "not completed";
            }))
            .build();
        AgentRunner runner = new AgentRunner(
            new InMemoryAgentTurnStore(), new InMemoryAgentLoader(agent));
        AgentTurn started = runner.start(agent, "stop tool");
        ExecutorService executor = Executors.newSingleThreadExecutor();
        Future<AgentTurn> result = executor.submit(() -> runner.run(started));
        assertTrue(entered.await(5, TimeUnit.SECONDS));

        AgentTurn stopped = runner.stopAndWait(started.getId(), 5000);
        AgentTurn completed = result.get(5, TimeUnit.SECONDS);
        executor.shutdownNow();

        assertEquals(AgentTurnStatus.CANCELLED, stopped.getStatus());
        assertEquals(AgentTurnStatus.CANCELLED, completed.getStatus());
        List<ToolMessage> messages = toolMessages(completed);
        assertEquals(2, messages.size());
        assertEquals("stop-1", messages.get(0).getToolCallId());
        assertEquals("stop-2", messages.get(1).getToolCallId());
    }

    @Test
    public void stopAndWaitShouldWaitWhenToolIgnoresInterrupt() throws Exception {
        AgentScenarioTestSupport.QueueChatModel model = new AgentScenarioTestSupport.QueueChatModel();
        model.enqueue(prompt -> toolCalls(new ToolCall("uncooperative-1", "uncooperative", "{}")));
        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        CountDownLatch exited = new CountDownLatch(1);
        Agent agent = Agent.builder("uncooperative-stop")
            .chatModel(model)
            .tool(tool("uncooperative", args -> {
                entered.countDown();
                try {
                    release.await();
                } catch (InterruptedException ignored) {
                    // 模拟不响应中断的外部 SDK；只有业务层显式释放后才真正退出。
                    await(release);
                } finally {
                    exited.countDown();
                }
                return "released";
            }))
            .build();
        AgentRunner runner = new AgentRunner(
            new InMemoryAgentTurnStore(), new InMemoryAgentLoader(agent));
        AgentTurn started = runner.start(agent, "stop uncooperative tool");
        ExecutorService executor = Executors.newSingleThreadExecutor();
        Future<AgentTurn> execution = executor.submit(() -> runner.run(started));
        assertTrue(entered.await(5, TimeUnit.SECONDS));

        long begin = System.nanoTime();
        AgentTurn stopped = runner.stopAndWait(started.getId(), 250);
        long elapsedMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - begin);
        assertEquals(AgentTurnStatus.CANCELLED, stopped.getStatus());
        assertTrue("stopAndWait returned before the timeout while tool was still running",
            elapsedMillis >= 200);
        assertFalse(exited.await(50, TimeUnit.MILLISECONDS));

        release.countDown();
        assertEquals(AgentTurnStatus.CANCELLED, execution.get(5, TimeUnit.SECONDS).getStatus());
        assertTrue(exited.await(5, TimeUnit.SECONDS));
        executor.shutdownNow();
    }

    @Test
    public void shouldNotifyToolStopHandlersBeforeInterruptingTool() throws Exception {
        AgentScenarioTestSupport.QueueChatModel model = new AgentScenarioTestSupport.QueueChatModel();
        model.enqueue(prompt -> toolCalls(new ToolCall("notify-stop-1", "notify-stop", "{}")));
        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch released = new CountDownLatch(1);
        AtomicInteger callbacks = new AtomicInteger();
        Agent agent = Agent.builder("notify-stop")
            .chatModel(model)
            .tool(tool("notify-stop", args -> {
                AgentToolContext context = AgentToolContext.current();
                context.getCancellation().onStop(() -> {
                    callbacks.incrementAndGet();
                    released.countDown();
                });
                entered.countDown();
                await(released);
                return "released";
            }))
            .build();
        AgentRunner runner = new AgentRunner(
            new InMemoryAgentTurnStore(), new InMemoryAgentLoader(agent));
        AgentTurn started = runner.start(agent, "notify tool stop");
        ExecutorService executor = Executors.newSingleThreadExecutor();
        Future<AgentTurn> execution = executor.submit(() -> runner.run(started));
        assertTrue(entered.await(5, TimeUnit.SECONDS));

        AgentTurn stopped = runner.stopAndWait(started.getId(), 5000);
        assertEquals(AgentTurnStatus.CANCELLED, stopped.getStatus());
        assertEquals(AgentTurnStatus.CANCELLED, execution.get(5, TimeUnit.SECONDS).getStatus());
        assertEquals(1, callbacks.get());
        executor.shutdownNow();
    }

    @Test(timeout = 10000)
    public void shouldNotifyToolStopHandlersOnTimeoutWithoutCancellingTurn() {
        QueueChatModel model = new QueueChatModel();
        model.enqueue(prompt -> toolCalls(new ToolCall("slow-1", "slow", "{}")));
        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch released = new CountDownLatch(1);
        Agent agent = Agent.builder("tool-timeout")
            .chatModel(model)
            .executionPolicy(AgentExecutionPolicy.builder().toolExecutionTimeoutMillis(10).build())
            .tool(tool("slow", args -> {
                AgentToolContext.current().getCancellation().onStop(released::countDown);
                entered.countDown();
                await(released);
                return "released";
            }))
            .build();
        AgentRunner runner = AgentRunner.builder()
            .options(AgentRunnerOptions.builder().toolExecutor(task -> {
                AgentRunnerOptions.defaults().getToolExecutor().execute(task);
                // 等待回调注册完成，再开始计算工具超时。
                await(entered);
            }).build()).build();

        AgentTurn turn = runner.run(agent, "slow");

        assertEquals(AgentTurnStatus.FAILED, turn.getStatus());
        assertTrue(turn.getError().getCause() instanceof TimeoutException);
        assertFalse(turn.isCancellationRequested());
        assertEquals(0, released.getCount());
    }

    @Test
    public void shouldAcceptNewConversationMessageAfterStoppedTurnIsTerminal() throws Exception {
        CountDownLatch entered = new CountDownLatch(1);
        AtomicInteger calls = new AtomicInteger();
        ChatModel model = new ChatModel() {
            @Override
            public AiMessageResponse chat(Prompt prompt, ChatOptions options) {
                if (calls.incrementAndGet() == 1) {
                    entered.countDown();
                    try {
                        Thread.sleep(30_000);
                    } catch (InterruptedException error) {
                        Thread.currentThread().interrupt();
                        throw new IllegalStateException("model stopped", error);
                    }
                }
                return response(prompt, new AiMessage("continued"));
            }

            @Override
            public void chatStream(Prompt prompt, StreamResponseListener listener,
                                   ChatOptions options) {
                throw new UnsupportedOperationException();
            }
        };
        Agent agent = Agent.builder("stop-conversation").chatModel(model).build();
        DefaultChatMemory memory = new DefaultChatMemory("stop-conversation");
        InMemoryAgentTurnStore store = new InMemoryAgentTurnStore();
        InMemoryAgentLoader loader = new InMemoryAgentLoader(agent);
        AgentRunner runner = AgentRunner.builder()
            .turnStore(store).agentLoader(loader)
            .chatMemoryProvider(id -> memory).build();
        AgentTurn started = runner.start(agent, "stop-conversation", "first question");
        ExecutorService executor = Executors.newSingleThreadExecutor();
        Future<AgentTurn> first = executor.submit(() -> runner.run(started));
        assertTrue(entered.await(5, TimeUnit.SECONDS));

        AgentTurn stopped = runner.stopAndWait(started.getId(), 5000);
        assertEquals(AgentTurnStatus.CANCELLED, stopped.getStatus());
        assertEquals(AgentTurnStatus.CANCELLED, first.get(5, TimeUnit.SECONDS).getStatus());

        AgentTurn next = runner.submitMessage(agent, "stop-conversation", "second question");
        AgentTurn completed = runner.run(next);
        executor.shutdownNow();

        assertEquals(AgentTurnStatus.COMPLETED, completed.getStatus());
        assertEquals("continued", completed.getFinalOutput());
        assertEquals(2, calls.get());
    }

    @Test
    public void shouldResumeMultipleToolsInOriginalOrderAfterApproval() {
        AgentScenarioTestSupport.QueueChatModel model =
            new AgentScenarioTestSupport.QueueChatModel();
        model.enqueue(prompt -> toolCalls(
            new ToolCall("first-1", "first", "{}"),
            new ToolCall("second-1", "second", "{}")));
        model.enqueue(prompt -> new AiMessage("done"));
        List<String> executions = new ArrayList<>();
        Agent agent = Agent.builder("multi-tool-approval")
            .chatModel(model)
            .tool(tool("first", args -> {
                executions.add("first");
                return "one";
            }))
            .tool(tool("second", args -> {
                executions.add("second");
                return "two";
            }))
            .toolApprovalPolicy((turn, call, value) -> "first".equals(call.getName())
                ? ToolApprovalDecision.REQUIRE_APPROVAL : ToolApprovalDecision.ALLOW)
            .build();
        AgentRunner runner = new AgentRunner(
            new InMemoryAgentTurnStore(), new InMemoryAgentLoader(agent));

        AgentTurn waiting = runner.run(agent, "input");
        AgentTurn completed = runner.resume(waiting,
            AgentResumeCommand.approveTool("first-1"));

        assertEquals(Arrays.asList("first", "second"), executions);
        assertEquals(AgentTurnStatus.COMPLETED, completed.getStatus());
        assertEquals(2, toolMessages(completed).size());
        assertEquals("first-1", toolMessages(completed).get(0).getToolCallId());
        assertEquals("second-1", toolMessages(completed).get(1).getToolCallId());
    }

    @Test
    public void shouldReturnStructuredDirectDenialWithoutExecutingTool() {
        AgentScenarioTestSupport.QueueChatModel model =
            new AgentScenarioTestSupport.QueueChatModel();
        model.enqueue(prompt -> toolCalls(new ToolCall("delete-1", "delete", "{}")));
        model.enqueue(prompt -> new AiMessage("denied handled"));
        AtomicInteger executions = new AtomicInteger();
        Agent agent = Agent.builder("direct-denial")
            .chatModel(model)
            .tool(tool("delete", args -> executions.incrementAndGet()))
            .toolApprovalPolicy((turn, call, value) -> ToolApprovalDecision.deny()
                .code("POLICY_DENY").reason("protected resource")
                .metadata("rule", "R-7").build())
            .build();

        AgentTurn completed = new AgentRunner().run(agent, "delete");

        assertEquals(0, executions.get());
        ToolMessage denied = toolMessages(completed).get(0);
        assertTrue(denied.getContent().contains("POLICY_DENY"));
        assertTrue(denied.getContent().contains("protected resource"));
        assertTrue(denied.getContent().contains("R-7"));
    }

    @Test
    public void shouldConvertMalformedToolArgumentsToErrorMessage() {
        AgentScenarioTestSupport.QueueChatModel model =
            new AgentScenarioTestSupport.QueueChatModel();
        model.enqueue(prompt -> toolCalls(new ToolCall("bad-1", "lookup", "{invalid")));
        model.enqueue(prompt -> new AiMessage("recovered"));
        Agent agent = Agent.builder("malformed-arguments")
            .chatModel(model)
            .tool(tool("lookup", args -> "unused"))
            .executionPolicy(AgentExecutionPolicy.builder()
                .toolErrorStrategy(ToolErrorStrategy.RETURN_ERROR_TO_MODEL)
                .build())
            .build();

        AgentTurn completed = new AgentRunner().run(agent, "input");

        assertEquals(AgentTurnStatus.COMPLETED, completed.getStatus());
        assertTrue(toolMessages(completed).get(0).getContent().contains("error"));
    }

    @Test
    public void shouldFailAfterModelRetryAttemptsAreExhausted() {
        AgentScenarioTestSupport.QueueChatModel model =
            new AgentScenarioTestSupport.QueueChatModel();
        model.enqueue(prompt -> {
            throw new RuntimeException("failure-1");
        });
        model.enqueue(prompt -> {
            throw new RuntimeException("failure-2");
        });
        model.enqueue(prompt -> {
            throw new RuntimeException("failure-3");
        });
        Agent agent = Agent.builder("retry-exhaustion")
            .chatModel(model)
            .executionPolicy(AgentExecutionPolicy.builder()
                .retryPolicy(AgentRetryPolicy.builder().maxRetries(2)
                    .initialDelayMillis(0).maxDelayMillis(0).build())
                .build())
            .build();
        AgentRunner runner = new AgentRunner(
            new InMemoryAgentTurnStore(), new InMemoryAgentLoader(agent));

        AgentTurn turn = runner.run(agent, "input");
        runner.resume(turn.getId(), AgentResumeCommand.retry());
        AgentTurn finalAttempt = runner.resume(turn.getId(), AgentResumeCommand.retry());

        assertEquals(AgentTurnStatus.RETRY_SCHEDULED, turn.getStatus());
        assertEquals(AgentTurnStatus.FAILED, finalAttempt.getStatus());
        assertEquals(3, model.getCallCount());
        assertEquals(2, finalAttempt.getRetryCount());
    }

    @Test
    public void shouldFailCleanlyWhenModelReturnsNoResponse() {
        ChatModel model = new ChatModel() {
            @Override
            public AiMessageResponse chat(Prompt prompt, ChatOptions options) {
                return null;
            }

            @Override
            public void chatStream(Prompt prompt, StreamResponseListener listener,
                                   ChatOptions options) {
                throw new UnsupportedOperationException();
            }
        };

        AgentTurn turn = new AgentRunner().run(Agent.builder("null-response")
            .chatModel(model).build(), "input");

        assertEquals(AgentTurnStatus.FAILED, turn.getStatus());
        assertTrue(turn.getError().getMessage().contains("null response"));
    }

    @Test
    public void shouldAllowOnlyOneConcurrentResumeToSnapshot() throws Exception {
        InMemoryAgentTurnStore store = new InMemoryAgentTurnStore();
        Agent agent = Agent.builder("concurrent-resume")
            .chatModel(new AgentScenarioTestSupport.QueueChatModel()).build();
        InMemoryAgentLoader registry = new InMemoryAgentLoader(agent);
        AgentRunner creator = new AgentRunner(store, registry);
        AgentTurn waiting = creator.start(agent, "input");
        creator.suspend(waiting, AgentSuspension.userInput("value"));
        AgentRunner firstRunner = new AgentRunner(store, registry);
        AgentRunner secondRunner = new AgentRunner(store, registry);
        AgentTurn first = firstRunner.restore(waiting.getId());
        AgentTurn second = secondRunner.restore(waiting.getId());
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger success = new AtomicInteger();
        AtomicInteger conflicts = new AtomicInteger();
        ExecutorService executor = Executors.newFixedThreadPool(2);
        executor.submit(() -> resume(firstRunner, first, start, success, conflicts));
        executor.submit(() -> resume(secondRunner, second, start, success, conflicts));
        start.countDown();
        executor.shutdown();
        assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));

        assertEquals(1, success.get());
        assertEquals(1, conflicts.get());
        assertEquals(AgentTurnStatus.RUNNING, creator.restore(waiting.getId()).getStatus());
    }

    private void resume(AgentRunner runner, AgentTurn turn, CountDownLatch start,
                        AtomicInteger success, AtomicInteger conflicts) {
        await(start);
        try {
            runner.submitResume(turn, AgentResumeCommand.userInput("answer"));
            success.incrementAndGet();
        } catch (AgentTurnVersionConflictException expected) {
            conflicts.incrementAndGet();
        }
    }

    private boolean hasEventWithContent(List<AgentEvent> events,
                                        AgentEventType type, String content) {
        for (AgentEvent event : events) {
            if (event.getType() == type && content.equals(event.getData().get("content"))) {
                return true;
            }
        }
        return false;
    }

    private int countTerminalEvents(List<AgentEvent> events) {
        int result = 0;
        for (AgentEvent event : events) {
            if (event.getType() == AgentEventType.TURN_COMPLETED
                || event.getType() == AgentEventType.TURN_FAILED
                || event.getType() == AgentEventType.TURN_CANCELLED
                || event.getType() == AgentEventType.BUDGET_EXCEEDED) result++;
        }
        return result;
    }

    private List<ToolMessage> toolMessages(AgentTurn turn) {
        List<ToolMessage> result = new ArrayList<>();
        for (Message message : turn.getPrompt().getMemory().getMessages(Integer.MAX_VALUE)) {
            if (message instanceof ToolMessage) result.add((ToolMessage) message);
        }
        return result;
    }

    private static void await(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(error);
        }
    }
}
