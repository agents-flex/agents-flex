package com.agentsflex.video.loopling;

import com.agentsflex.core.model.client.AgentsFlexHttpClient;
import com.agentsflex.core.model.exception.ModelException;
import com.agentsflex.core.model.image.Image;
import com.agentsflex.core.model.video.BaseVideoModel;
import com.agentsflex.core.model.video.GenerateVideoRequest;
import com.agentsflex.core.model.video.Video;
import com.agentsflex.core.model.video.VideoResponse;
import com.agentsflex.core.model.video.VideoTaskStatus;
import com.agentsflex.core.util.StringUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import okhttp3.Response;
import okhttp3.ResponseBody;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * loopling 视频生成模型。
 * <p>
 * 生成视频会产生费用，因此只有服务端明确拒绝提交才返回失败。提交结果不明确时抛出 {@link ModelException}，
 * 查询失败时返回非终态的 {@link VideoTaskStatus#UNKNOWN}。
 */
public class LooplingVideoModel extends BaseVideoModel<LooplingVideoModelConfig> {
    /**
     * 幂等键的 option 名称。使用同一个键重复提交同一请求只会得到同一个任务；未设置时每次提交随机生成。
     */
    public static final String IDEMPOTENCY_KEY = "idempotency_key";

    private static final long MINUTE_MILLIS = 60_000L;
    private static final int MAX_ERROR_LENGTH = 500;
    /**
     * loopling 限制同一个 API Key 同时上传的文件数量，因此逐个上传；提交和查询不受影响。
     */
    private static final Object UPLOAD_LOCK = new Object();

    private final AgentsFlexHttpClient agentsFlexHttpClient;

    /**
     * 使用指定配置创建 loopling 视频模型。
     *
     * @param config API Key、默认模型和轮询参数
     */
    public LooplingVideoModel(LooplingVideoModelConfig config) {
        this(config, AgentsFlexHttpClient.getDefault());
    }

    LooplingVideoModel(LooplingVideoModelConfig config, AgentsFlexHttpClient agentsFlexHttpClient) {
        super(config);
        if (agentsFlexHttpClient == null) throw new IllegalArgumentException("httpClient must not be null");
        this.agentsFlexHttpClient = agentsFlexHttpClient;
    }

    /**
     * 提交视频生成任务。
     *
     * @return 任务 ID 和当前状态；参数不合法或服务端明确拒绝时返回错误响应，此时没有产生费用
     * @throws ModelException 提交结果不明确，任务可能已经开始；异常消息包含重新提交所需的幂等键
     */
    @Override
    protected VideoResponse doGenerate(GenerateVideoRequest request) {
        String invalid = validate(request);
        if (invalid != null) return VideoResponse.error("InvalidParameter", invalid);

        JSONObject payload = new JSONObject();
        payload.put("metadata", Collections.singletonMap("client", "agents-flex"));
        payload.putAll(request.getOptions());
        Object customKey = payload.remove(IDEMPOTENCY_KEY);
        String idempotencyKey = customKey != null ? customKey.toString() : UUID.randomUUID().toString();
        payload.put("model", StringUtil.hasText(request.getModel()) ? request.getModel() : config.getModel());
        putIfNotNull(payload, "prompt", request.getPrompt());
        putIfNotNull(payload, "resolution", request.getResolution());
        putIfNotNull(payload, "aspect_ratio", request.getAspectRatio());
        putIfNotNull(payload, "duration", request.getDuration());
        putIfNotNull(payload, "generate_audio", request.getGenerateAudio());
        putIfNotNull(payload, "seed", request.getSeed());
        putIfNotNull(payload, "watermark", request.getWatermark());
        try {
            if (request.getFirstFrame() != null) payload.put("first_frame_url", toInput(request.getFirstFrame()));
            if (request.getLastFrame() != null) payload.put("last_frame_url", toInput(request.getLastFrame()));
            if (request.getReferenceImages() != null && !request.getReferenceImages().isEmpty()) {
                List<String> references = new ArrayList<>();
                for (Image image : request.getReferenceImages()) references.add(toInput(image));
                payload.put("reference_image_urls", references);
            }
        } catch (IOException | UncheckedIOException | IllegalArgumentException e) {
            return VideoResponse.error("InvalidImage", "The video was not submitted: " + e.getMessage());
        }
        return submit(payload, idempotencyKey);
    }

    private String validate(GenerateVideoRequest request) {
        if (request.getSourceVideo() != null || StringUtil.hasText(request.getAudioUrl())) {
            return "agents-flex-video-loopling does not support sourceVideo or audioUrl";
        }
        if (request.getWidth() != null || request.getHeight() != null) {
            return "loopling takes resolution and aspectRatio instead of width and height";
        }
        return validateConnection();
    }

    private String validateConnection() {
        if (StringUtil.noText(config.getApiKey())) return "loopling API key must not be empty";
        if (!LooplingVideoModelConfig.ENDPOINT.equals(config.getEndpoint())) {
            return "The loopling API key is only sent to " + LooplingVideoModelConfig.ENDPOINT;
        }
        return null;
    }

    private VideoResponse submit(JSONObject payload, String idempotencyKey) {
        Map<String, String> headers = headers();
        headers.put("Idempotency-Key", idempotencyKey);
        int status;
        JSONObject root;
        try (Response response = agentsFlexHttpClient.executeResponse(
            config.getFullUrl(), "POST", headers, payload.toJSONString(), null)) {
            status = response.code();
            root = readJson(response);
        } catch (IOException | UncheckedIOException e) {
            throw unconfirmed("connection lost", idempotencyKey, e);
        }

        JSONObject error = errorOf(root);
        // loopling 自己的错误格式表示请求被拒绝且未计费；409、500 和其他格式（例如网关页面）不能说明任务是否已开始。
        if (error != null && status != 409 && status != 500) {
            return VideoResponse.error(error.getString("code"), limit(error.getString("message")));
        }
        if (status / 100 != 2 || root == null || StringUtil.noText(root.getString("id"))) {
            throw unconfirmed(describe(status, error), idempotencyKey, null);
        }
        return parseGeneration(root);
    }

    /**
     * 查询任务。除任务不存在外，查询失败都返回 {@link VideoTaskStatus#UNKNOWN} 并保留任务 ID，可继续查询。
     */
    @Override
    public VideoResponse getResult(String taskId) {
        if (StringUtil.noText(taskId)) return VideoResponse.error("taskId must not be empty");
        String invalid = validateConnection();
        if (invalid != null) return failedQuery(taskId, "InvalidParameter", invalid);

        try {
            return queryTask(agentsFlexHttpClient, taskId, headers(), content -> parseQuery(taskId, content));
        } catch (UncheckedIOException e) {
            return failedQuery(taskId, null, "loopling status query failed: " + e.getMessage());
        }
    }

    private static VideoResponse parseQuery(String taskId, String content) {
        JSONObject root = parseJson(content);
        if (root != null && StringUtil.hasText(root.getString("status"))) return parseGeneration(root);

        JSONObject error = errorOf(root);
        if (error == null) return failedQuery(taskId, null, "loopling returned an unexpected status response");
        VideoResponse failed = failedQuery(taskId, error.getString("code"), limit(error.getString("message")));
        if ("generation_not_found".equals(error.getString("code"))) failed.setStatus(VideoTaskStatus.FAILED);
        return failed;
    }

    /**
     * 提交任务并等待结束。
     * <p>
     * {@code config.timeoutMillis} 为 0（默认值）时跟随服务端返回的 {@code deadline_at}，最晚等到该时间之后一分钟；
     * 大于 0 时使用这个固定时长。
     */
    @Override
    public VideoResponse generateAndWait(GenerateVideoRequest request) {
        if (config.getTimeoutMillis() > 0) return super.generateAndWait(request);
        VideoResponse response = generate(request);
        if (response.isTerminal()) return response;

        String taskId = response.getTaskId();
        Object estimatedSeconds = response.getMetadata("estimated_seconds");
        long interval = Math.max(config.getPollIntervalMillis(),
            estimatedSeconds instanceof Number ? ((Number) estimatedSeconds).longValue() * 100L : 0L);
        long giveUpAt = giveUpAt(response, System.currentTimeMillis() + 61 * MINUTE_MILLIS);
        while (System.currentTimeMillis() < giveUpAt) {
            try {
                Thread.sleep(Math.min(interval, Math.max(1L, giveUpAt - System.currentTimeMillis())));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return failedQuery(taskId, null, "Interrupted while waiting for video task " + taskId);
            }
            response = getResult(taskId);
            if (response.isTerminal()) return response;
            giveUpAt = giveUpAt(response, giveUpAt);
        }
        VideoResponse timeout = failedQuery(taskId, null, "Timed out waiting for video task " + taskId);
        timeout.setStatus(VideoTaskStatus.TIMED_OUT);
        return timeout;
    }

    private static long giveUpAt(VideoResponse response, long fallback) {
        Object deadline = response.getMetadata("deadline_at");
        if (deadline == null) return fallback;
        try {
            return Instant.parse(deadline.toString()).toEpochMilli() + MINUTE_MILLIS;
        } catch (DateTimeParseException e) {
            return fallback;
        }
    }

    private static VideoResponse parseGeneration(JSONObject root) {
        VideoResponse response = new VideoResponse();
        response.setTaskId(root.getString("id"));
        response.setStatus(mapStatus(root.getString("status")));
        if (response.getStatus() == VideoTaskStatus.FAILED) {
            JSONObject error = root.getJSONObject("error");
            response.setError(true);
            response.setErrorCode(error == null ? null : error.getString("code"));
            response.setErrorMessage(error == null ? null : limit(error.getString("message")));
        }
        JSONObject result = root.getJSONObject("video");
        if (result != null && StringUtil.hasText(result.getString("url"))) {
            Video video = Video.ofUrl(result.getString("url"));
            video.setMimeType(result.getString("content_type"));
            video.setDuration(result.getInteger("duration_seconds"));
            response.addVideo(video);
        }
        root.values().removeIf(Objects::isNull);
        response.setMetadataMap(root);
        return response;
    }

    private static VideoTaskStatus mapStatus(String status) {
        if ("queued".equals(status)) return VideoTaskStatus.QUEUED;
        if ("running".equals(status)) return VideoTaskStatus.RUNNING;
        if ("succeeded".equals(status)) return VideoTaskStatus.SUCCEEDED;
        if ("failed".equals(status)) return VideoTaskStatus.FAILED;
        if ("cancelled".equals(status) || "canceled".equals(status)) return VideoTaskStatus.CANCELED;
        return VideoTaskStatus.UNKNOWN;
    }

    /**
     * 远程地址直接使用；内存图片先上传，再使用返回的文件 ID。
     */
    private String toInput(Image image) throws IOException {
        String input = image == null ? null : image.getUrlOrBase64();
        if (StringUtil.noText(input)) throw new IllegalArgumentException("an image has no URL or data");
        if (!input.startsWith("data:")) return input;
        byte[] bytes = Base64.getDecoder().decode(input.substring(input.indexOf(',') + 1));
        synchronized (UPLOAD_LOCK) {
            try (Response response = agentsFlexHttpClient.multipart(config.getEndpoint() + "/files", headers(),
                Collections.singletonMap("file", bytes))) {
                JSONObject root = readJson(response);
                String fileId = root == null ? null : root.getString("id");
                if (response.isSuccessful() && StringUtil.hasText(fileId)) return fileId;
                throw new IOException("image upload failed: " + describe(response.code(), errorOf(root)));
            }
        }
    }

    private Map<String, String> headers() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + config.getApiKey());
        return headers;
    }

    private static JSONObject readJson(Response response) throws IOException {
        ResponseBody body = response.body();
        return parseJson(body == null ? null : body.string());
    }

    private static JSONObject parseJson(String text) {
        try {
            return JSON.parseObject(text);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static JSONObject errorOf(JSONObject root) {
        Object value = root == null ? null : root.get("error");
        if (!(value instanceof JSONObject)) return null;
        JSONObject error = (JSONObject) value;
        return StringUtil.hasText(error.getString("type")) && StringUtil.hasText(error.getString("message"))
            ? error : null;
    }

    private static String describe(int status, JSONObject error) {
        return error == null ? "HTTP " + status : limit(error.getString("message"));
    }

    private static String limit(String message) {
        return message == null || message.length() <= MAX_ERROR_LENGTH
            ? message : message.substring(0, MAX_ERROR_LENGTH);
    }

    private static VideoResponse failedQuery(String taskId, String errorCode, String errorMessage) {
        VideoResponse response = VideoResponse.error(errorCode, errorMessage);
        response.setTaskId(taskId);
        response.setStatus(VideoTaskStatus.UNKNOWN);
        return response;
    }

    private static ModelException unconfirmed(String reason, String idempotencyKey, Exception cause) {
        return new ModelException("loopling did not confirm the submission (" + reason + "). The video may already be " +
            "running and billed. Submit the same request again with addOption(\"" + IDEMPOTENCY_KEY + "\", \"" +
            idempotencyKey + "\") to get that task instead of a second one.", cause);
    }

    private static void putIfNotNull(JSONObject object, String key, Object value) {
        if (value != null) object.put(key, value);
    }
}
