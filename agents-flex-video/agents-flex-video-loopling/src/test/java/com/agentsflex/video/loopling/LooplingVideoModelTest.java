package com.agentsflex.video.loopling;

import com.agentsflex.core.model.client.AgentsFlexHttpClient;
import com.agentsflex.core.model.exception.ModelException;
import com.agentsflex.core.model.image.Image;
import com.agentsflex.core.model.video.GenerateVideoRequest;
import com.agentsflex.core.model.video.Video;
import com.agentsflex.core.model.video.VideoResponse;
import com.agentsflex.core.model.video.VideoTaskStatus;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import okio.Buffer;
import org.junit.Test;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import static org.junit.Assert.*;

public class LooplingVideoModelTest {
    private static final String QUEUED = "{\"id\":\"vgen_1\",\"object\":\"video.generation\",\"status\":\"queued\"," +
        "\"model\":\"happywan\",\"seed\":null,\"ink_reserved\":8,\"estimated_seconds\":0}";
    private static final String RUNNING = "{\"id\":\"vgen_1\",\"status\":\"running\",\"progress\":40}";
    private static final String SUCCEEDED = "{\"id\":\"vgen_1\",\"status\":\"succeeded\",\"usd_payg_charged\":0.08," +
        "\"video\":{\"url\":\"https://files.example/clip.mp4?sig=1\",\"content_type\":\"video/mp4\"," +
        "\"duration_seconds\":2}}";

    private final StubInterceptor api = new StubInterceptor();
    private final LooplingVideoModelConfig config = new LooplingVideoModelConfig();
    private final LooplingVideoModel model = new LooplingVideoModel(config,
        new AgentsFlexHttpClient(new OkHttpClient.Builder().addInterceptor(api).build()));

    public LooplingVideoModelTest() {
        config.setApiKey("test-key");
        config.setModel(LooplingVideoModels.HAPPYWAN);
        config.setPollIntervalMillis(1);
    }

    @Test
    public void shouldSubmitAndReturnTheFinishedVideo() {
        api.answer(202, QUEUED).answer(200, RUNNING).answer(200, SUCCEEDED);
        GenerateVideoRequest request = request();
        request.setResolution("480p");
        request.setAspectRatio("9:16");
        request.setGenerateAudio(false);
        request.addOption("user", "customer-7");

        VideoResponse submitted = model.generate(request);
        assertEquals("vgen_1", submitted.getTaskId());
        assertEquals(VideoTaskStatus.QUEUED, submitted.getStatus());
        Request sent = api.requests.get(0);
        assertEquals("https://loopling.ai/v1/video/generations", sent.url().toString());
        assertEquals("Bearer test-key", sent.header("Authorization"));
        assertNotNull(sent.header("Idempotency-Key"));
        assertEquals(JSON.parseObject("{\"model\":\"happywan\",\"prompt\":\"A paper boat\",\"resolution\":\"480p\"," +
            "\"aspect_ratio\":\"9:16\",\"duration\":2,\"generate_audio\":false,\"user\":\"customer-7\"," +
            "\"metadata\":{\"client\":\"agents-flex\"}}"), api.json(0));

        VideoResponse running = model.getResult("vgen_1");
        assertEquals("https://loopling.ai/v1/video/generations/vgen_1", api.requests.get(1).url().toString());
        assertEquals(VideoTaskStatus.RUNNING, running.getStatus());
        assertEquals(40, running.getMetadata("progress"));

        VideoResponse finished = model.getResult("vgen_1");
        assertEquals(VideoTaskStatus.SUCCEEDED, finished.getStatus());
        assertEquals("https://files.example/clip.mp4?sig=1", finished.getVideo().getUrl());
        assertEquals("video/mp4", finished.getVideo().getMimeType());
        assertEquals("0.08", finished.getMetadata("usd_payg_charged").toString());
    }

    @Test
    public void shouldUploadLocalImagesAndPassUrlsThrough() {
        api.answer(201, "{\"id\":\"file_a\"}").answer(202, QUEUED);
        GenerateVideoRequest request = request();
        request.setFirstFrame(Image.ofBytes(new byte[]{1, 2, 3}, "image/png"));
        request.setLastFrame(Image.ofUrl("https://example.com/last.png"));

        assertFalse(model.generate(request).isError());

        assertEquals("https://loopling.ai/v1/files", api.requests.get(0).url().toString());
        assertTrue(api.bodies.get(0).contains("name=\"file\""));
        assertEquals("file_a", api.json(1).getString("first_frame_url"));
        assertEquals("https://example.com/last.png", api.json(1).getString("last_frame_url"));

        GenerateVideoRequest references = request();
        references.addReferenceImage(Image.ofUrl("https://example.com/a.png"));
        api.answer(202, QUEUED);
        model.generate(references);
        assertEquals(JSONArray.of("https://example.com/a.png"), api.json(2).getJSONArray("reference_image_urls"));
    }

    @Test
    public void shouldNotSubmitWhenAnUploadFails() {
        api.answer(413, error("payload_too_large", "it is over 30 MiB"));
        GenerateVideoRequest request = request();
        request.setFirstFrame(Image.ofBytes(new byte[]{1}, "image/png"));

        VideoResponse response = model.generate(request);

        assertEquals(VideoTaskStatus.FAILED, response.getStatus());
        assertTrue(response.getErrorMessage().contains("it is over 30 MiB"));
        assertEquals(1, api.requests.size());
    }

    @Test
    public void shouldTreatRefusalsAsFinal() {
        for (int status : new int[]{400, 401, 402, 403, 404, 413, 422, 429, 502, 503}) {
            api.answer(status, error("refused_" + status, "Reason " + status));
            VideoResponse response = model.generate(request());
            assertEquals(VideoTaskStatus.FAILED, response.getStatus());
            assertEquals("refused_" + status, response.getErrorCode());
            assertEquals("Reason " + status, response.getErrorMessage());
        }
    }

    @Test
    public void shouldReportAnUnconfirmedSubmissionWithItsIdempotencyKey() {
        api.answer(409, error("idempotency_conflict", "The key belongs to a different request"))
            .answer(500, error("internal_error", "Something failed"))
            .answer(502, "<html>Bad gateway</html>")
            .answer(202, "{}")
            .answer(0, null);
        for (int i = 0; i < 5; i++) {
            try {
                model.generate(request());
                fail("Expected ModelException");
            } catch (ModelException expected) {
                String key = api.requests.get(i).header("Idempotency-Key");
                assertTrue(expected.getMessage().contains(key));
            }
        }

        String key = api.requests.get(4).header("Idempotency-Key");
        GenerateVideoRequest repeated = request();
        repeated.addOption(LooplingVideoModel.IDEMPOTENCY_KEY, key);
        api.answer(202, QUEUED);
        assertEquals("vgen_1", model.generate(repeated).getTaskId());
        assertEquals(key, api.requests.get(5).header("Idempotency-Key"));
        assertEquals(api.json(4), api.json(5));
        assertNotEquals(key, api.requests.get(3).header("Idempotency-Key"));
    }

    @Test
    public void shouldKeepTheTaskWhenAStatusQueryFails() {
        api.answer(429, error("rate_limit_exceeded", "Too many requests"))
            .answer(503, "<html>Unavailable</html>")
            .answer(401, error("invalid_api_key", "The key was revoked"))
            .answer(200, "<html>Sign in</html>")
            .answer(0, null);
        for (int i = 0; i < 5; i++) {
            VideoResponse response = model.getResult("vgen_1");
            assertTrue(response.isError());
            assertFalse(response.isTerminal());
            assertEquals("vgen_1", response.getTaskId());
        }

        api.answer(404, error("generation_not_found", "No such generation"));
        assertEquals(VideoTaskStatus.FAILED, model.getResult("vgen_1").getStatus());
    }

    @Test
    public void shouldKeepWaitingWhenStatusQueriesFail() {
        api.answer(202, QUEUED).answer(503, "busy").answer(0, null).answer(200, RUNNING).answer(200, SUCCEEDED);

        VideoResponse response = model.generateAndWait(request());

        assertEquals(VideoTaskStatus.SUCCEEDED, response.getStatus());
        assertEquals(5, api.requests.size());
    }

    @Test
    public void shouldFollowTheDeadlineOfTheLatestAnswer() {
        api.answer(202, withDeadline(QUEUED, Instant.now().plusSeconds(3600)))
            .answer(200, withDeadline(RUNNING, Instant.now().plusSeconds(7200)))
            .answer(200, withDeadline(RUNNING, Instant.now().minusSeconds(61)));

        VideoResponse response = model.generateAndWait(request());

        assertEquals(VideoTaskStatus.TIMED_OUT, response.getStatus());
        assertEquals("vgen_1", response.getTaskId());
        assertEquals(3, api.requests.size());
    }

    @Test
    public void shouldReturnTheReasonOfAFailedGeneration() {
        StringBuilder reason = new StringBuilder("The content check refused the prompt. ");
        while (reason.length() < 600) reason.append('x');
        api.answer(200, "{\"id\":\"vgen_1\",\"status\":\"failed\",\"ink_charged\":0,\"error\":{" +
            "\"code\":\"content_rejected\",\"message\":\"" + reason + "\"}}");

        VideoResponse response = model.getResult("vgen_1");

        assertTrue(response.isError());
        assertEquals("content_rejected", response.getErrorCode());
        assertEquals(reason.substring(0, 500), response.getErrorMessage());
    }

    @Test
    public void shouldNeverSendTheKeyToAnotherHost() {
        config.setEndpoint("https://example.com/v1");

        assertTrue(model.generate(request()).isError());
        assertEquals(VideoTaskStatus.UNKNOWN, model.getResult("vgen_1").getStatus());
        assertTrue(api.requests.isEmpty());
    }

    @Test
    public void shouldRejectWhatTheModelCannotDoBeforeSubmitting() {
        GenerateVideoRequest frame = request();
        frame.setDuration(5);
        frame.setFirstFrame(Image.ofUrl("https://example.com/first.png"));
        frame.setModel(LooplingVideoModels.MAGI_2);
        assertTrue(model.generate(frame).getErrorMessage().contains("generationMode"));

        frame.setModel(LooplingVideoModels.PIXVERSE_V7);
        frame.setLastFrame(Image.ofUrl("https://example.com/last.png"));
        assertTrue(model.generate(frame).getErrorMessage().contains("generationMode"));

        GenerateVideoRequest size = request();
        size.setSize(1280, 720);
        assertTrue(model.generate(size).getErrorMessage().contains("resolution"));

        GenerateVideoRequest source = request();
        source.setModel("future-model");
        source.setSourceVideo(Video.ofUrl("https://example.com/source.mp4"));
        assertTrue(model.generate(source).getErrorMessage().contains("sourceVideo"));
        assertTrue(api.requests.isEmpty());
    }

    private static GenerateVideoRequest request() {
        GenerateVideoRequest request = new GenerateVideoRequest();
        request.setPrompt("A paper boat");
        request.setDuration(2);
        return request;
    }

    private static String error(String code, String message) {
        return "{\"error\":{\"type\":\"some_error\",\"code\":\"" + code + "\",\"message\":\"" + message + "\"}}";
    }

    private static String withDeadline(String generation, Instant deadline) {
        JSONObject root = JSON.parseObject(generation);
        root.put("deadline_at", deadline.toString());
        return root.toJSONString();
    }

    private static class StubInterceptor implements Interceptor {
        private final Deque<Object[]> answers = new ArrayDeque<>();
        private final List<Request> requests = new ArrayList<>();
        private final List<String> bodies = new ArrayList<>();

        /** status 为 0 时模拟连接中断。 */
        private StubInterceptor answer(int status, String body) {
            answers.add(new Object[]{status, body});
            return this;
        }

        private JSONObject json(int index) {
            return JSON.parseObject(bodies.get(index));
        }

        @Override
        public Response intercept(Chain chain) throws IOException {
            Buffer sent = new Buffer();
            if (chain.request().body() != null) chain.request().body().writeTo(sent);
            requests.add(chain.request());
            bodies.add(sent.readUtf8());
            Object[] answer = answers.remove();
            if ((int) answer[0] == 0) throw new IOException("connection reset");
            return new Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                .code((int) answer[0]).message("stub").body(ResponseBody.create((String) answer[1], null)).build();
        }
    }
}
