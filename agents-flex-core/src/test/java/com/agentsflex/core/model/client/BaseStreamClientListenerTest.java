package com.agentsflex.core.model.client;

import com.agentsflex.core.message.ToolCall;
import com.agentsflex.core.model.chat.ChatContext;
import com.agentsflex.core.model.chat.StreamResponseListener;
import com.agentsflex.core.model.chat.response.AiMessageResponse;
import com.agentsflex.core.model.exception.ModelOverloadedException;
import com.agentsflex.core.parser.impl.DefaultAiMessageParser;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class BaseStreamClientListenerTest {

    private static final String PARTIAL = "{\"choices\":[{\"delta\":{\"content\":\"partial\"}}]}";

    /**
     * Records the callbacks in order.
     */
    private static class Recorder implements StreamResponseListener {
        final List<String> events = new ArrayList<>();
        Throwable error;
        StreamContext context;

        @Override
        public void onMessage(StreamContext context, AiMessageResponse response) {
            events.add(response.getMessage().isFinalDelta() ? "final" : "message");
        }

        @Override
        public void onError(StreamContext context, Throwable err) {
            events.add("error");
            error = err;
        }

        @Override
        public void onClose(StreamContext context) {
            events.add("close");
            this.context = context;
        }
    }

    private static Recorder stream(String... lines) {
        ChatContext chatContext = new ChatContext();
        chatContext.setStreaming(true);
        Recorder recorder = new Recorder();
        BaseStreamClientListener listener = new BaseStreamClientListener(null, chatContext, null, recorder,
            DefaultAiMessageParser.getOpenAIMessageParser());
        listener.onStart(null);
        for (String line : lines) {
            listener.onMessage(null, line);
        }
        listener.onStop(null);
        return recorder;
    }

    @Test
    public void errorEventEndsTheStreamAsAFailure() {
        Recorder recorder = stream(PARTIAL,
            "{\"error\":{\"message\":\"upstream failed\",\"type\":\"server_error\",\"code\":\"overloaded\"}}",
            "[DONE]");

        assertEquals(Arrays.asList("message", "error", "close"), recorder.events);
        assertTrue(recorder.error instanceof ModelOverloadedException);
        assertEquals("upstream failed", recorder.error.getMessage());
        assertTrue(recorder.context.isError());
        assertNull(recorder.context.getFullMessage());
    }

    @Test
    public void errorEventCanBePlainText() {
        Recorder recorder = stream(PARTIAL, "{\"error\":\"upstream failed\"}", "[DONE]");

        assertEquals(Arrays.asList("message", "error", "close"), recorder.events);
        assertEquals("upstream failed", recorder.error.getMessage());
    }

    @Test
    public void emptyErrorFieldIsNotAFailure() {
        Recorder recorder = stream(
            "{\"error\":null,\"choices\":[{\"delta\":{\"content\":\"a\"}}]}",
            "{\"error\":{},\"choices\":[{\"delta\":{\"content\":\"b\"}}]}",
            "[DONE]");

        assertEquals(Arrays.asList("message", "message", "final", "close"), recorder.events);
        assertEquals("ab", recorder.context.getFullMessage().getFullContent());
    }

    private static ToolCall toolCall(String finishReason, String... arguments) {
        List<String> lines = new ArrayList<>();
        lines.add("{\"choices\":[{\"delta\":{\"tool_calls\":[{\"index\":0,\"id\":\"c1\",\"function\":{\"name\":\"delete_order\",\"arguments\":\"\"}}]}}]}");
        for (String part : arguments) {
            lines.add("{\"choices\":[{\"delta\":{\"tool_calls\":[{\"index\":0,\"function\":{\"arguments\":\"" + part + "\"}}]}}]}");
        }
        lines.add("{\"choices\":[{\"delta\":{},\"finish_reason\":\"" + finishReason + "\"}]}");
        lines.add("[DONE]");
        return stream(lines.toArray(new String[0])).context.getFullMessage().getToolCalls().get(0);
    }

    @Test
    public void argumentsCutAtTheOutputLimitAreNotCompleted() {
        // The model was writing {"id":123}.
        ToolCall cut = toolCall("length", "{\\\"id\\\":", "12");

        IllegalStateException error = assertThrows(IllegalStateException.class, cut::getArgsMap);
        assertTrue(error.getMessage(), error.getMessage().contains("delete_order"));
        assertThrows(IllegalStateException.class, toolCall("length")::getArgsMap);
    }

    @Test
    public void completeArgumentsAreReadWhateverEndedTheReply() {
        assertEquals(123, toolCall("length", "{\\\"id\\\":123}").getArgsMap().get("id"));
        assertEquals(123, toolCall("tool_calls", "{\\\"id\\\":123").getArgsMap().get("id"));
    }

    @Test
    public void everyToolCallOfADeltaIsKept() {
        Recorder recorder = stream(
            "{\"choices\":[{\"delta\":{\"tool_calls\":[" +
                "{\"index\":0,\"id\":\"c1\",\"function\":{\"name\":\"get_weather\",\"arguments\":\"{\\\"city\\\":\\\"Paris\\\"}\"}}]}}]}",
            "{\"choices\":[{\"delta\":{\"tool_calls\":[" +
                "{\"index\":1,\"id\":\"c2\",\"function\":{\"name\":\"get_weather\",\"arguments\":\"{\\\"city\\\":\\\"Rome\\\"}\"}}," +
                "{\"index\":2,\"id\":\"c3\",\"function\":{\"name\":\"get_time\",\"arguments\":\"{\\\"city\\\":\\\"Rome\\\"}\"}}]}}]}",
            "{\"choices\":[{\"delta\":{},\"finish_reason\":\"tool_calls\"}]}",
            "[DONE]");

        List<ToolCall> calls = recorder.context.getFullMessage().getToolCalls();
        assertEquals(3, calls.size());
        assertEquals("c1", calls.get(0).getId());
        assertEquals("Paris", calls.get(0).getArgsMap().get("city"));
        assertEquals("c2", calls.get(1).getId());
        assertEquals("Rome", calls.get(1).getArgsMap().get("city"));
        assertEquals("c3", calls.get(2).getId());
        assertEquals("get_time", calls.get(2).getName());
    }

    @Test
    public void interleavedArgumentsFollowTheToolCallIndex() {
        Recorder recorder = stream(
            "{\"choices\":[{\"delta\":{\"tool_calls\":[" +
                "{\"index\":0,\"id\":\"c1\",\"function\":{\"name\":\"get_weather\",\"arguments\":\"{\\\"city\\\":\"}}," +
                "{\"index\":1,\"id\":\"c2\",\"function\":{\"name\":\"get_weather\",\"arguments\":\"{\\\"city\\\":\"}}]}}]}",
            "{\"choices\":[{\"delta\":{\"tool_calls\":[" +
                "{\"index\":1,\"function\":{\"arguments\":\"\\\"Rome\\\"}\"}}," +
                "{\"index\":0,\"function\":{\"arguments\":\"\\\"Paris\\\"}\"}}]}}]}",
            "[DONE]");

        List<ToolCall> calls = recorder.context.getFullMessage().getToolCalls();
        assertEquals(2, calls.size());
        assertEquals("c1", calls.get(0).getId());
        assertEquals("{\"city\":\"Paris\"}", calls.get(0).getArguments());
        assertEquals("c2", calls.get(1).getId());
        assertEquals("{\"city\":\"Rome\"}", calls.get(1).getArguments());
    }

    @Test
    public void differentIdsStartSeparateCallsEvenWhenTheIndexIsReused() {
        Recorder recorder = stream(
            "{\"choices\":[{\"delta\":{\"tool_calls\":[{\"index\":0,\"id\":\"c1\",\"function\":{\"name\":\"get_time\",\"arguments\":\"{}\"}}]}}]}",
            "{\"choices\":[{\"delta\":{\"tool_calls\":[{\"index\":0,\"id\":\"c2\",\"function\":{\"name\":\"get_time\",\"arguments\":\"{\"}}]}}]}",
            "{\"choices\":[{\"delta\":{\"tool_calls\":[{\"index\":0,\"function\":{\"arguments\":\"}\"}}]}}]}",
            "[DONE]");

        List<ToolCall> calls = recorder.context.getFullMessage().getToolCalls();
        assertEquals(2, calls.size());
        assertEquals("c2", calls.get(1).getId());
        assertEquals("{}", calls.get(1).getArguments());
    }

    @Test
    public void missingIndicesFallBackToTheLastCall() {
        Recorder recorder = stream(
            "{\"choices\":[{\"delta\":{\"tool_calls\":[{\"index\":0,\"id\":\"c1\",\"function\":{\"name\":\"get_time\",\"arguments\":\"{\"}}]}}]}",
            "{\"choices\":[{\"delta\":{\"tool_calls\":[{\"function\":{\"arguments\":\"}\"}}]}}]}",
            "{\"choices\":[{\"delta\":{\"tool_calls\":[{\"id\":\"c2\",\"function\":{\"name\":\"get_time\",\"arguments\":\"{\"}}]}}]}",
            "{\"choices\":[{\"delta\":{\"tool_calls\":[{\"function\":{\"arguments\":\" \",\"name\":\"get_time\"}}]}}]}",
            "{\"choices\":[{\"delta\":{\"tool_calls\":[{\"index\":1,\"function\":{\"arguments\":\"}\"}}]}}]}",
            "[DONE]");

        List<ToolCall> calls = recorder.context.getFullMessage().getToolCalls();
        assertEquals(2, calls.size());
        assertEquals("{}", calls.get(0).getArguments());
        assertEquals("{ }", calls.get(1).getArguments());
    }

    @Test
    public void nothingIsDeliveredAfterAnUnreadableEvent() {
        Recorder recorder = stream(PARTIAL, "not json", PARTIAL, "[DONE]");

        assertEquals(Arrays.asList("message", "error", "close"), recorder.events);
    }
}
