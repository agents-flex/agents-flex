package com.agentsflex.image.minimax;

import com.agentsflex.core.model.client.OkHttpClientUtil;
import com.agentsflex.core.model.image.BaseImageModel;
import com.agentsflex.core.model.image.GenerateImageRequest;
import com.agentsflex.core.model.image.Image;
import com.agentsflex.core.model.image.ImageResponse;
import com.agentsflex.core.util.StringUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONException;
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

/** Synchronous text-to-image generation using the MiniMax H3 API. */
public class MiniMaxImageModel extends BaseImageModel<MiniMaxImageModelConfig> {
    private static final MediaType JSON_TYPE = MediaType.get("application/json; charset=utf-8");
    private static final OkHttpClient CLIENT = OkHttpClientUtil.buildDefaultClient().newBuilder()
        .callTimeout(0, TimeUnit.SECONDS)
        .readTimeout(600, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false)
        .followRedirects(false)
        .build();

    public MiniMaxImageModel(MiniMaxImageModelConfig config) {
        super(config);
    }

    @Override
    protected ImageResponse doGenerate(GenerateImageRequest request) {
        if (StringUtil.noText(request.getPrompt())) return ImageResponse.error("A prompt is required");
        if (StringUtil.noText(config.getApiKey())) return ImageResponse.error("An API key is required");
        if (request.getInputImages() != null && !request.getInputImages().isEmpty()) {
            return ImageResponse.error("H3 text-to-image generation does not accept input images");
        }
        if (request.getN() != null && (request.getN() < 1 || request.getN() > 10)) {
            return ImageResponse.error("n must be between 1 and 10");
        }
        if (request.getOption("stream") != null && !Boolean.FALSE.equals(request.getOption("stream"))) {
            return ImageResponse.error("Streaming is unavailable through the synchronous image API");
        }

        JSONObject payload = new JSONObject();
        payload.put("model", StringUtil.hasText(request.getModel()) ? request.getModel() : config.getModel());
        payload.put("prompt", request.getPrompt());
        payload.put("size", resolveResolutionForValidation(request));
        payload.put("n", request.getN());
        payload.put("response_format", request.getResponseFormat());
        payload.put("output_format", request.getOutputFormat());
        for (String option : new String[]{"aspect_ratio", "area", "output_compression", "disable_prompt_enhanced"}) {
            payload.put(option, request.getOption(option));
        }
        if (request.getPromptExtend() != null) payload.put("disable_prompt_enhanced", !request.getPromptExtend());
        Object watermark = request.getWatermark() != null ? request.getWatermark() : request.getOption("aigc_watermark");
        if (watermark != null) {
            if (!MiniMaxImageModelConfig.CHINA_ENDPOINT.equalsIgnoreCase(config.getEndpoint())) {
                return ImageResponse.error("The watermark option requires the China endpoint");
            }
            payload.put("aigc_watermark", watermark);
        }

        Request post = new Request.Builder().url(config.getFullUrl())
            .header("Authorization", "Bearer " + config.getApiKey())
            .post(new GenerationBody(payload.toJSONString()))
            .build();
        try (Response response = CLIENT.newCall(post).execute()) {
            String body = response.body() == null ? "" : response.body().string();
            return parse(response.code(), JSON.parseObject(body));
        } catch (JSONException e) {
            return ImageResponse.error("Invalid MiniMax image response");
        } catch (IOException e) {
            return ImageResponse.error("MiniMax image request failed: " + e.getMessage());
        }
    }

    private static ImageResponse parse(int status, JSONObject root) {
        if (root == null) return ImageResponse.error("Empty MiniMax image response (HTTP " + status + ")");
        ImageResponse result = new ImageResponse();
        result.setMetadataMap(root);
        JSONObject error = root.getJSONObject("error");
        if (status != 200 || error != null) {
            result.setError(true);
            result.setErrorCode(String.valueOf(status));
            result.setErrorMessage(error != null && StringUtil.hasText(error.getString("message"))
                ? error.getString("message") : "Image generation failed (HTTP " + status + ")");
            return result;
        }
        JSONArray items = root.getJSONArray("data");
        if (items != null) {
            for (int i = 0; i < items.size(); i++) {
                JSONObject item = items.getJSONObject(i);
                if (item == null || item.get("error") != null) continue;
                if (StringUtil.hasText(item.getString("url"))) {
                    result.addImage(item.getString("url"));
                } else if (StringUtil.hasText(item.getString("b64_json"))) {
                    Image image = new Image();
                    image.setB64Json(item.getString("b64_json"));
                    String format = root.getString("output_format");
                    image.setMimeType("image/" + (StringUtil.hasText(format) ? format : "jpeg"));
                    result.addImage(image);
                }
            }
        }
        if (result.getImages().isEmpty()) {
            result.setError(true);
            result.setErrorMessage("No images returned");
        }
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
