package com.agentsflex.threed.volcengine;

import com.agentsflex.core.model.client.AgentsFlexHttpClient;
import com.agentsflex.core.model.image.Image;
import com.agentsflex.core.model.threed.BaseThreeDModel;
import com.agentsflex.core.model.threed.GenerateThreeDRequest;
import com.agentsflex.core.model.threed.ThreeDAsset;
import com.agentsflex.core.model.threed.ThreeDGenerationMode;
import com.agentsflex.core.model.threed.ThreeDResponse;
import com.agentsflex.core.model.threed.ThreeDTaskStatus;
import com.agentsflex.core.util.StringUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Volcengine Ark Doubao Seed3D image-to-3D adapter. */
public class VolcengineThreeDModel extends BaseThreeDModel<VolcengineThreeDModelConfig> {
    private final AgentsFlexHttpClient httpClient;

    public VolcengineThreeDModel(VolcengineThreeDModelConfig config) {
        this(config, AgentsFlexHttpClient.getDefault());
    }

    VolcengineThreeDModel(VolcengineThreeDModelConfig config, AgentsFlexHttpClient httpClient) {
        super(config);
        if (httpClient == null) throw new IllegalArgumentException("httpClient must not be null");
        this.httpClient = httpClient;
    }

    @Override
    protected ThreeDResponse doGenerate(GenerateThreeDRequest request, ThreeDGenerationMode mode, String model) {
        String validationError = validateRequest(request, mode);
        if (validationError != null) return ThreeDResponse.error(validationError);
        String image = imageValue(request.getReferenceImage() != null ? request.getReferenceImage() : request.getReferenceImages().get(0));
        if (!StringUtil.hasText(image)) return ThreeDResponse.error("Volcengine Seed3D requires an image URL or image data");

        List<JSONObject> content = new ArrayList<>();
        JSONObject imageItem = new JSONObject();
        imageItem.put("type", "image_url");
        JSONObject imageUrl = new JSONObject();
        imageUrl.put("url", image);
        imageItem.put("image_url", imageUrl);
        content.add(imageItem);
        String command = buildCommand(request);
        if (StringUtil.hasText(command)) {
            JSONObject textItem = new JSONObject();
            textItem.put("type", "text");
            textItem.put("text", command);
            content.add(0, textItem);
        }

        JSONObject payload = new JSONObject();
        payload.put("model", model);
        payload.put("content", new JSONArray(content));
        String raw = httpClient.post(config.getFullUrl(), headers(), payload.toJSONString());
        return parse(raw);
    }

    private String validateRequest(GenerateThreeDRequest request, ThreeDGenerationMode mode) {
        if (!StringUtil.hasText(config.getApiKey())) return "apiKey must not be empty";
        if (mode == ThreeDGenerationMode.TEXT_TO_3D) return "Volcengine Seed3D model " + config.getModel() + " requires an input image; text-to-3D is not supported";
        if (StringUtil.hasText(request.getPrompt())) return "Volcengine Seed3D text input is reserved for subdivisionlevel and fileformat flags; prompt text is not supported";
        int count = request.getReferenceImages().size() + (request.getReferenceImage() == null ? 0 : 1);
        if (count != 1) return "Volcengine Seed3D accepts exactly one input image";
        if (request.getNegativePrompt() != null || request.getTexture() != null || request.getPbr() != null ||
            request.getSeed() != null || request.getPolygonCount() != null) {
            return "Volcengine Seed3D does not support negativePrompt, texture, pbr, seed, or polygonCount fields";
        }
        if (request.getTargetFormats().size() > 1) return "Volcengine Seed3D accepts one target format per task";
        if (!request.getTargetFormats().isEmpty()) {
            String format = request.getTargetFormats().get(0).toLowerCase();
            if (!"glb".equals(format) && !"obj".equals(format) && !"usd".equals(format) && !"usdz".equals(format)) {
                return "Volcengine Seed3D supports glb, obj, usd, and usdz output formats";
            }
        }
        for (String key : request.getOptions().keySet()) {
            if (!"subdivisionlevel".equals(key)) return "Unsupported Volcengine Seed3D option: " + key;
        }
        Object subdivision = request.getOption("subdivisionlevel");
        if (subdivision != null && !"low".equalsIgnoreCase(String.valueOf(subdivision)) &&
            !"medium".equalsIgnoreCase(String.valueOf(subdivision)) && !"high".equalsIgnoreCase(String.valueOf(subdivision))) {
            return "subdivisionlevel must be low, medium, or high";
        }
        return null;
    }

    private String buildCommand(GenerateThreeDRequest request) {
        StringBuilder command = new StringBuilder();
        String subdivision = request.getOption("subdivisionlevel") == null ? null : String.valueOf(request.getOption("subdivisionlevel"));
        if (subdivision != null) {
            command.append("--subdivisionlevel ").append(subdivision.toLowerCase());
        }
        if (!request.getTargetFormats().isEmpty()) {
            if (command.length() > 0) command.append(' ');
            command.append("--fileformat ").append(request.getTargetFormats().get(0).toLowerCase());
        }
        return command.toString();
    }

    private String imageValue(Image image) {
        if (image == null) return null;
        return StringUtil.hasText(image.getUrl()) ? image.getUrl() : image.getUrlOrBase64();
    }

    @Override
    public ThreeDResponse getResult(String taskId) {
        if (!StringUtil.hasText(taskId)) return ThreeDResponse.error("taskId must not be empty");
        if (!StringUtil.hasText(config.getApiKey())) return ThreeDResponse.error("apiKey must not be empty");
        String path = config.getQueryPath().replace("{taskId}", taskId);
        return parse(httpClient.get(config.getEndpoint() + path, headers()));
    }

    private Map<String, String> headers() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + config.getApiKey());
        headers.put("Content-Type", "application/json");
        return headers;
    }

    private ThreeDResponse parse(String raw) {
        if (!StringUtil.hasText(raw)) return ThreeDResponse.error("response is empty");
        JSONObject root;
        try { root = JSON.parseObject(raw); }
        catch (Exception e) { return ThreeDResponse.error("Invalid JSON response: " + raw); }
        String code = root.getString("code");
        String message = root.getString("message");
        String taskId = root.getString("id");
        if (taskId == null) taskId = root.getString("task_id");
        String statusValue = root.getString("status");
        if (taskId == null && (code != null || message != null)) {
            ThreeDResponse error = ThreeDResponse.error(code, message == null ? "Volcengine request failed" : message);
            error.putMetadata("provider.response", root);
            return error;
        }
        ThreeDResponse response = new ThreeDResponse();
        response.setTaskId(taskId);
        response.setStatus(mapStatus(statusValue));
        response.setErrorCode(code);
        response.setErrorMessage(message);
        if (response.getStatus() == ThreeDTaskStatus.FAILED) response.setError(true);
        JSONObject content = root.getJSONObject("content");
        if (content != null && StringUtil.hasText(content.getString("file_url"))) {
            ThreeDAsset asset = ThreeDAsset.ofUrl(content.getString("file_url"), "zip");
            asset.setMimeType("application/zip");
            response.addAsset(asset);
            if (root.getString("fileformat") != null) response.putMetadata("provider.fileFormat", root.getString("fileformat"));
            if (root.getString("subdivisionlevel") != null) response.putMetadata("provider.subdivisionLevel", root.getString("subdivisionlevel"));
        }
        if (root.containsKey("usage")) response.putMetadata("usage", root.get("usage"));
        response.putMetadata("provider.response", root);
        return response;
    }

    private ThreeDTaskStatus mapStatus(String value) {
        if (value == null) return ThreeDTaskStatus.UNKNOWN;
        switch (value.toLowerCase()) {
            case "queued": return ThreeDTaskStatus.QUEUED;
            case "pending":
            case "created":
            case "submitted": return ThreeDTaskStatus.SUBMITTED;
            case "running": return ThreeDTaskStatus.RUNNING;
            case "succeeded": return ThreeDTaskStatus.SUCCEEDED;
            case "failed": return ThreeDTaskStatus.FAILED;
            case "cancelled":
            case "canceled": return ThreeDTaskStatus.CANCELED;
            default: return ThreeDTaskStatus.UNKNOWN;
        }
    }
}
