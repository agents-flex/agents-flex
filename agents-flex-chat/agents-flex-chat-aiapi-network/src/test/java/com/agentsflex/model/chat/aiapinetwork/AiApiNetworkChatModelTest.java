package com.agentsflex.model.chat.aiapinetwork;

import com.agentsflex.core.model.chat.response.AiMessageResponse;
import com.agentsflex.core.prompt.SimplePrompt;
import com.sun.net.httpserver.HttpServer;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class AiApiNetworkChatModelTest {

    private HttpServer server;
    private volatile String path;
    private volatile String authorization;
    private volatile String body;

    @Before
    public void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            path = exchange.getRequestURI().getPath();
            authorization = exchange.getRequestHeaders().getFirst("Authorization");
            body = read(exchange.getRequestBody());
            byte[] answer = ("{\"id\":\"1\",\"object\":\"chat.completion\",\"model\":\"deepseek-v4.1-flash\",\"choices\":[{\"index\":0,"
                + "\"message\":{\"role\":\"assistant\",\"content\":\"Paris\"},\"finish_reason\":\"stop\"}],"
                + "\"usage\":{\"prompt_tokens\":1,\"completion_tokens\":1,\"total_tokens\":2}}").getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, answer.length);
            exchange.getResponseBody().write(answer);
            exchange.close();
        });
        server.start();
    }

    @After
    public void tearDown() {
        server.stop(0);
    }

    @Test
    public void defaultsPointToAiApi() {
        AiApiNetworkConfig config = new AiApiNetworkConfig();
        assertEquals("aiapi-network", config.getProvider());
        assertEquals("https://api.aiapi.network/v1/chat/completions", config.getFullUrl());
    }

    @Test
    public void sendsModelAndKeyToChatCompletions() {
        AiApiNetworkConfig config = new AiApiNetworkConfig();
        config.setEndpoint("http://127.0.0.1:" + server.getAddress().getPort());
        config.setApiKey("test-key");
        config.setModel("deepseek-v4.1-flash");

        AiMessageResponse response = new AiApiNetworkChatModel(config).chat(new SimplePrompt("What is the capital of France?"));

        assertEquals("Paris", response.getMessage().getContent());
        assertEquals("/v1/chat/completions", path);
        assertEquals("Bearer test-key", authorization);
        assertTrue(body, body.contains("\"model\":\"deepseek-v4.1-flash\""));
    }

    private static String read(InputStream input) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[1024];
        for (int size; (size = input.read(buffer)) > 0; ) {
            output.write(buffer, 0, size);
        }
        return new String(output.toByteArray(), StandardCharsets.UTF_8);
    }
}
