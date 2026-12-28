package com.agentsflex.video.haryai;

import com.agentsflex.core.model.image.Image;
import com.agentsflex.core.model.video.GenerateVideoRequest;
import com.agentsflex.core.model.video.Video;
import com.agentsflex.core.model.video.VideoResponse;
import com.agentsflex.core.model.video.VideoTaskStatus;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.sun.net.httpserver.HttpServer;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;

public class HaryAIVideoModelTest {
    private static final String TASKS = "/api/v3/contents/generations/tasks";

    private final List<String> requests = new ArrayList<>();
    private HttpServer server;
    private HaryAIVideoModel model;
    private int status = 200;
    private String answer;
    private String body;
    private String authorization;

    @Before
    public void startServer() throws Exception {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            requests.add(exchange.getRequestMethod() + " " + exchange.getRequestURI());
            authorization = exchange.getRequestHeaders().getFirst("Authorization");
            ByteArrayOutputStream received = new ByteArrayOutputStream();
            InputStream in = exchange.getRequestBody();
            for (int next = in.read(); next >= 0; next = in.read()) received.write(next);
            body = new String(received.toByteArray(), StandardCharsets.UTF_8);
            byte[] bytes = answer.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();

        HaryAIVideoModelConfig config = new HaryAIVideoModelConfig();
        config.setApiKey("test-key");
        config.setEndpoint("http://127.0.0.1:" + server.getAddress().getPort());
        model = new HaryAIVideoModel(config);
    }

    @After
    public void stopServer() {
        server.stop(0);
    }

    @Test
    public void shouldSubmitAndQueryTask() {
        GenerateVideoRequest request = new GenerateVideoRequest();
        request.setPrompt("A paper boat drifts across a pond");
        request.setFirstFrame(Image.ofUrl("https://example.com/first.png"));
        request.setResolution("720p");
        request.setAspectRatio("16:9");
        request.setDuration(5);

        answer = "{\"id\":\"task-1\"}";
        VideoResponse submitted = model.generate(request);
        assertEquals("task-1", submitted.getTaskId());
        assertEquals(VideoTaskStatus.SUBMITTED, submitted.getStatus());
        assertEquals("Bearer test-key", authorization);
        JSONObject payload = JSON.parseObject(body);
        assertEquals("doubao-seedance-2-6-flash-261215", payload.getString("model"));
        assertEquals("720p", payload.getString("resolution"));
        assertEquals("16:9", payload.getString("ratio"));
        assertEquals(5, payload.getIntValue("duration"));
        JSONArray content = payload.getJSONArray("content");
        assertEquals("text", content.getJSONObject(0).getString("type"));
        assertEquals("first_frame", content.getJSONObject(1).getString("role"));

        answer = "{\"id\":\"task-1\",\"status\":\"succeeded\",\"content\":{\"video_url\":\"https://example.com/video.mp4\"}}";
        VideoResponse result = model.getResult("task-1");
        assertEquals(VideoTaskStatus.SUCCEEDED, result.getStatus());
        assertEquals("https://example.com/video.mp4", result.getVideo().getUrl());
        assertEquals("POST " + TASKS, requests.get(0));
        assertEquals("GET " + TASKS + "/task-1", requests.get(1));
    }

    @Test
    public void shouldReportRefusal() {
        GenerateVideoRequest request = new GenerateVideoRequest();
        request.setPrompt("A paper boat");

        status = 402;
        answer = "{\"error\":{\"code\":\"InternalServiceError\",\"message\":\"Your balance has run out\"}}";
        VideoResponse refused = model.generate(request);
        assertTrue(refused.isError());
        assertEquals("Your balance has run out", refused.getErrorMessage());

        answer = "{\"code\":402,\"message\":\"Your balance has run out\"}";
        VideoResponse withoutTask = model.generate(request);
        assertTrue(withoutTask.isError());
        assertTrue(withoutTask.getErrorMessage().contains("Your balance has run out"));
    }

    @Test
    public void shouldRefuseWhatTheModelDoesNotOfferBeforeSubmitting() {
        GenerateVideoRequest resolution = new GenerateVideoRequest();
        resolution.setModel(HaryAIVideoModels.SEEDANCE_2_6);
        resolution.setResolution("480p");
        assertTrue(model.generate(resolution).isError());

        GenerateVideoRequest duration = new GenerateVideoRequest();
        duration.setModel(HaryAIVideoModels.SEEDANCE_2_0_MINI);
        duration.setDuration(16);
        assertTrue(model.generate(duration).isError());

        GenerateVideoRequest edit = new GenerateVideoRequest();
        edit.setSourceVideo(Video.ofUrl("https://example.com/source.mp4"));
        assertTrue(model.generate(edit).isError());

        assertTrue(requests.isEmpty());
    }

    @Test
    public void shouldLeaveOtherModelsToTheServer() {
        HaryAIVideoModelConfig config = new HaryAIVideoModelConfig();
        assertEquals("https://api.haryai.com" + TASKS, config.getFullUrl());
        config.setModel("dreamina-seedance-2-6-261215");
        assertNull(config.getSupportedResolutions());
        assertNull(config.getSupportedDurations());
    }
}
