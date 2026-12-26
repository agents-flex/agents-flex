package com.agentsflex.core.model.client;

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

    @Test
    public void nothingIsDeliveredAfterAnUnreadableEvent() {
        Recorder recorder = stream(PARTIAL, "not json", PARTIAL, "[DONE]");

        assertEquals(Arrays.asList("message", "error", "close"), recorder.events);
    }
}
