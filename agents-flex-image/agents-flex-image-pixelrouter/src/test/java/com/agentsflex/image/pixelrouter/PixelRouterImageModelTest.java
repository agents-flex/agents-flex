package com.agentsflex.image.pixelrouter;

import com.agentsflex.core.model.image.GenerateImageRequest;
import com.alibaba.fastjson2.JSONObject;
import com.sun.net.httpserver.HttpServer;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.*;

public class PixelRouterImageModelTest {
    @Test
    public void pollsOnceAndRejectsBatches() throws Exception {
        AtomicInteger posts = new AtomicInteger();
        String id = "live_12345678-1111-2222-3333-444444444444";
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/generations", exchange -> {
            boolean submit = exchange.getRequestMethod().equals("POST");
            if (submit) {
                posts.incrementAndGet();
                assertNotNull(exchange.getRequestHeaders().getFirst("Idempotency-Key"));
            } else {
                assertEquals("/v1/generations/" + id, exchange.getRequestURI().getPath());
            }
            JSONObject data = JSONObject.of("id", id, "sandbox", false, "retry_after_seconds", 1);
            data.put("status", submit ? "pending" : "completed");
            if (!submit) {
                data.put("type", "image");
                data.put("model", "test/img");
                data.put("cost_usd", 0.02);
                data.put("output", "https://example.org/image");
            }
            byte[] bytes = data.toJSONString().getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        try {
            PixelRouterImageModelConfig config = new PixelRouterImageModelConfig();
            config.setEndpoint("http://127.0.0.1:" + server.getAddress().getPort());
            config.setApiKey("pr_live_fixture");
            PixelRouterImageModel model = new PixelRouterImageModel(config);
            GenerateImageRequest request = new GenerateImageRequest();
            request.setPrompt("An alpine lake");
            assertEquals(1, model.generate(request).getImages().size());
            request.setN(2);
            assertTrue(model.generate(request).isError());
            assertEquals(1, posts.get());
        } finally {
            server.stop(0);
        }
    }
}
