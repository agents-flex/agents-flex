package com.agentsflex.image.minimax;

import com.agentsflex.core.model.image.GenerateImageRequest;
import com.agentsflex.core.model.image.Image;
import com.agentsflex.core.model.image.ImageResponse;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.sun.net.httpserver.HttpServer;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.*;

public class MiniMaxImageModelTest {
    private final MiniMaxImageModelConfig config = new MiniMaxImageModelConfig();
    private final GenerateImageRequest request = new GenerateImageRequest();
    private final AtomicInteger calls = new AtomicInteger();
    private HttpServer server;
    private volatile JSONObject payload;
    private volatile String authorization;
    private String response;
    private int status = 200;

    @Before
    public void startServer() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/images/generations", exchange -> {
            try {
                calls.incrementAndGet();
                authorization = exchange.getRequestHeaders().getFirst("Authorization");
                payload = JSON.parseObject(exchange.getRequestBody(), JSONObject.class);
                byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                if (status == 503) exchange.getResponseHeaders().set("Retry-After", "0");
                exchange.sendResponseHeaders(status, bytes.length);
                exchange.getResponseBody().write(bytes);
            } finally {
                exchange.close();
            }
        });
        server.start();
        config.setEndpoint("http://127.0.0.1:" + server.getAddress().getPort());
        config.setApiKey("test-key");
        request.setPrompt("A snowy lake");
    }

    @After
    public void stopServer() {
        server.stop(0);
    }

    @Test
    public void returnsSuccessfulImagesAndKeepsPartialErrorsInTheirOriginalOrder() {
        response = "{\"data\":[{\"error\":{\"code\":\"1027\",\"message\":\"Image withheld\"}},"
            + "{\"url\":\"https://example.org/image.jpg\",\"size\":\"2720x1536\",\"revised_prompt\":\"Snowy lake\"}],"
            + "\"output_format\":\"jpeg\",\"request_id\":\"req-1\",\"usage\":{\"generated_images\":1}}";
        request.setN(2);
        request.setPromptExtend(false);
        request.addOption("aspect_ratio", "16:9");
        request.addOption("area", "2K");
        ImageResponse result = new MiniMaxImageModel(config).generate(request);

        assertFalse(result.isError());
        assertEquals(1, result.getImages().size());
        assertEquals("https://example.org/image.jpg", result.getImage().getUrl());
        JSONArray items = result.getMetadata("data", JSONArray.class, null);
        assertEquals("1027", items.getJSONObject(0).getJSONObject("error").getString("code"));
        assertEquals("Snowy lake", items.getJSONObject(1).getString("revised_prompt"));
        assertEquals("req-1", result.getMetadata("request_id"));
        assertEquals(1, calls.get());
        assertEquals("Bearer test-key", authorization);
        assertEquals("MiniMax-H3-Image", payload.getString("model"));
        assertEquals("A snowy lake", payload.getString("prompt"));
        assertEquals(2, payload.getIntValue("n"));
        assertEquals(true, payload.get("disable_prompt_enhanced"));
        assertEquals("16:9", payload.get("aspect_ratio"));
        assertEquals("2K", payload.get("area"));
        assertFalse(payload.containsKey("size"));
        assertFalse(payload.containsKey("aigc_watermark"));
    }

    @Test
    public void supportsHighspeedAndBase64() {
        response = "{\"data\":[{\"b64_json\":\"aW1hZ2U=\"}],\"output_format\":\"webp\"}";
        request.setModel(MiniMaxImageModelConfig.H3_IMAGE_HIGHSPEED);
        request.setSize(1024, 1024);
        request.setResponseFormat("b64_json");
        request.setOutputFormat("webp");
        request.addOption("output_compression", 90);

        ImageResponse result = new MiniMaxImageModel(config).generate(request);
        assertFalse(result.isError());
        assertEquals("aW1hZ2U=", result.getImage().getB64Json());
        assertEquals("image/webp", result.getImage().getMimeType());
        assertEquals("MiniMax-H3-Image-Highspeed", payload.getString("model"));
        assertEquals("1024x1024", payload.get("size"));
        assertEquals(90, payload.get("output_compression"));
        assertEquals("b64_json", payload.get("response_format"));
        assertEquals("webp", payload.get("output_format"));
    }

    @Test
    public void retainsAllImageErrorsOnHttpFailure() {
        status = 422;
        response = "{\"type\":\"error\",\"error\":{\"http_code\":\"422\",\"message\":\"All images withheld\"},"
            + "\"data\":[{\"error\":{\"code\":\"1027\",\"message\":\"Image withheld\"}}]}";
        ImageResponse result = new MiniMaxImageModel(config).generate(request);
        assertTrue(result.isError());
        assertEquals("422", result.getErrorCode());
        assertEquals("All images withheld", result.getErrorMessage());
        JSONArray items = result.getMetadata("data", JSONArray.class, null);
        assertEquals("1027", items.getJSONObject(0).getJSONObject("error").get("code"));
    }

    @Test
    public void neverReplaysAChargeablePost() {
        status = 503;
        response = "{\"error\":{\"message\":\"Unavailable\"}}";
        assertTrue(new MiniMaxImageModel(config).generate(request).isError());
        assertEquals(1, calls.get());
    }

    @Test
    public void validatesRegionalOptionsAndUnsupportedInputsBeforeSending() {
        MiniMaxImageModel model = new MiniMaxImageModel(config);
        request.addInputImage(Image.ofUrl("https://example.org/input.png"));
        assertTrue(model.generate(request).isError());
        request.setInputImages(null);
        request.setN(11);
        assertTrue(model.generate(request).isError());
        request.setN(1);
        request.addOption("stream", true);
        assertTrue(model.generate(request).isError());
        request.addOption("stream", false);
        request.setWatermark(true);
        assertTrue(model.generate(request).isError());
        assertEquals(0, calls.get());

        MiniMaxImageModelConfig regional = new MiniMaxImageModelConfig();
        assertEquals("https://api.minimax.io/v1/images/generations", regional.getFullUrl());
        assertFalse(regional.isSupportWatermark());
        regional.setEndpoint(MiniMaxImageModelConfig.CHINA_ENDPOINT);
        assertEquals("https://api.minimax.cn/v1/images/generations", regional.getFullUrl());
        assertTrue(regional.isSupportWatermark());
    }
}
