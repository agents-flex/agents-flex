package com.agentsflex.image.pixelrouter;

import com.agentsflex.core.model.client.OkHttpClientUtil;
import com.agentsflex.core.model.image.BaseImageModel;
import com.agentsflex.core.model.image.GenerateImageRequest;
import com.agentsflex.core.model.image.ImageResponse;
import com.agentsflex.core.util.StringUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okio.BufferedSink;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

/** Synchronous text-to-image generation using the Pixel Router API. */
public class PixelRouterImageModel extends BaseImageModel<PixelRouterImageModelConfig> {
    private static final MediaType JSON_TYPE = MediaType.get("application/json; charset=utf-8");
    private static final OkHttpClient CLIENT = OkHttpClientUtil.buildDefaultClient().newBuilder()
        .callTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false)
        .followRedirects(false)
        .build();

    public PixelRouterImageModel(PixelRouterImageModelConfig config) {
        super(config);
    }

    @Override
    protected ImageResponse doGenerate(GenerateImageRequest request) {
        if (StringUtil.noText(request.getPrompt())) return ImageResponse.error("A prompt is required");
        if (StringUtil.noText(config.getApiKey())) return ImageResponse.error("An API key is required");
        if (!config.getApiKey().startsWith("pr_live_")) return ImageResponse.error("A live key is required");
        if (request.getInputImages() != null && !request.getInputImages().isEmpty()
            || request.getN() != null && request.getN() != 1 || Boolean.TRUE.equals(request.getOption("stream"))
            || "b64_json".equals(request.getResponseFormat())) {
            return ImageResponse.error("Pixel Router requires one text-to-image URL result");
        }

        JSONObject payload = new JSONObject();
        String model = StringUtil.hasText(request.getModel()) ? request.getModel() : config.getModel();
        payload.put("model", model);
        payload.put("prompt", request.getPrompt());
        payload.put("type", "image");
        payload.put("max_cost", 0.10);
        if (request.getOption("aspect_ratio") != null) payload.put("aspect_ratio", request.getOption("aspect_ratio"));
        if (request.getResolution() != null) payload.put("resolution", request.getResolution());

        String token = java.util.UUID.randomUUID().toString();
        Request submit = new Request.Builder().url(config.getFullUrl())
            .header("Authorization", "Bearer " + config.getApiKey())
            .header("Idempotency-Key", token)
            .post(new GenerationBody(payload.toJSONString())).build();
        String id = null;
        try {
            long deadline = System.nanoTime() + TimeUnit.MINUTES.toNanos(15);
            JSONObject job = execute(submit);
            if (job.getString("id") == null || !job.getString("id").matches("live_[a-f0-9-]{36}")) {
                return ImageResponse.error("Invalid receipt for request " + token);
            }
            id = job.getString("id");
            while (id.equals(job.getString("id")) && Boolean.FALSE.equals(job.get("sandbox"))) {
                String status = job.getString("status");
                if ("completed".equals(status)) return completed(job, model, id);
                if (!"pending".equals(status) && !"unknown".equals(status)) break;
                int delay = Math.max(1, job.getIntValue("retry_after_seconds", 5));
                if (deadline - System.nanoTime() <= TimeUnit.SECONDS.toNanos(delay)) break;
                TimeUnit.SECONDS.sleep(delay);
                if (System.nanoTime() >= deadline) break;
                job = execute(new Request.Builder().url(config.getFullUrl() + "/" + id)
                    .header("Authorization", "Bearer " + config.getApiKey()).get().build());
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        } catch (IOException | RuntimeException ignored) {
            // Keep signed links and provider error bodies out of logs.
        }
        return ImageResponse.error("Check Pixel Router job " + (id == null ? token : id) + " before retrying");
    }

    private static JSONObject execute(Request request) throws IOException {
        try (Response response = CLIENT.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) throw new IOException();
            return JSON.parseObject(response.body().string());
        }
    }

    private static ImageResponse completed(JSONObject job, String model, String id) {
        String url = job.getString("output");
        double cost = job.get("cost_usd") instanceof Number ? job.getDoubleValue("cost_usd") : -1;
        if (url == null || !url.startsWith("https://") || !"image".equals(job.getString("type"))
            || !Double.isFinite(cost) || cost < 0 || cost > 0.10
            || !("auto".equals(model) || model.equals(job.getString("model")))) {
            return ImageResponse.error("Invalid image receipt for " + id);
        }
        ImageResponse result = new ImageResponse();
        result.addImage(url);
        result.setMetadataMap(JSONObject.of("id", id, "model", job.getString("model"), "cost_usd", cost));
        return result;
    }

    /** OkHttp must never replay a billed generation, including HTTP follow-ups. */
    private static final class GenerationBody extends RequestBody {
        private final byte[] bytes;

        GenerationBody(String json) {
            bytes = json.getBytes(StandardCharsets.UTF_8);
        }

        @Override
        public boolean isOneShot() {
            return true;
        }

        @Override
        public MediaType contentType() {
            return JSON_TYPE;
        }

        @Override
        public long contentLength() {
            return bytes.length;
        }

        @Override
        public void writeTo(BufferedSink sink) throws IOException {
            sink.write(bytes);
        }
    }
}
