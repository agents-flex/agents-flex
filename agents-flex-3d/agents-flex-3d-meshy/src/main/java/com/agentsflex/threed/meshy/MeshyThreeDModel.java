package com.agentsflex.threed.meshy;

import com.agentsflex.core.model.client.AgentsFlexHttpClient;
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

import java.util.HashMap;
import java.util.Map;

/**
 * Meshy 3D 服务适配器，支持文本生成和单图生成任务。
 */
public class MeshyThreeDModel extends BaseThreeDModel<MeshyThreeDModelConfig> {
    /**
     * 执行 Meshy 任务提交和状态查询的 HTTP 客户端。
     */
    private final AgentsFlexHttpClient httpClient;

    /**
     * 使用默认 HTTP 客户端创建 Meshy 适配器。
     */
    public MeshyThreeDModel(MeshyThreeDModelConfig config) {
        this(config, AgentsFlexHttpClient.getDefault());
    }

    /**
     * 使用指定 HTTP 客户端创建适配器，供测试替换真实网络请求。
     */
    MeshyThreeDModel(MeshyThreeDModelConfig config, AgentsFlexHttpClient httpClient) {
        super(config);
        if (httpClient == null) throw new IllegalArgumentException("httpClient must not be null");
        this.httpClient = httpClient;
    }

    /**
     * 按生成模式构造 Meshy 请求并提交异步任务。
     */
    @Override
    protected ThreeDResponse doGenerate(
        GenerateThreeDRequest request, ThreeDGenerationMode mode, String model) {
        if (!StringUtil.hasText(config.getApiKey()))
            return ThreeDResponse.error("apiKey must not be empty");
        if (mode == ThreeDGenerationMode.MULTIVIEW_TO_3D)
            return ThreeDResponse.error(
                "Meshy adapter currently supports text-to-3D and single-image-to-3D only");
        if (mode == ThreeDGenerationMode.TEXT_TO_3D && !StringUtil.hasText(request.getPrompt()))
            return ThreeDResponse.error("prompt must not be empty for text-to-3D");

        // Meshy 以 ai_model 和 should_texture 接收通用参数，再按文本或图片选择接口路径。
        JSONObject payload = new JSONObject();
        payload.put("ai_model", model);
        payload.putAll(request.getOptions());
        boolean shouldTexture = request.getTexture() == null || request.getTexture();
        payload.put("should_texture", shouldTexture);
        if (shouldTexture) payload.put("texture_model", config.getTextureModel());
        String path;
        if (mode == ThreeDGenerationMode.TEXT_TO_3D) {
            path = "/openapi/v2/text-to-3d";
            payload.put("mode", "preview");
            payload.put("prompt", request.getPrompt());
            if (StringUtil.hasText(request.getNegativePrompt()))
                payload.put("negative_prompt", request.getNegativePrompt());
        } else {
            path = "/openapi/v2/image-to-3d";
            String imageUrl = request.getReferenceImage().getUrl();
            if (!StringUtil.hasText(imageUrl))
                return ThreeDResponse.error("Meshy image-to-3D requires a publicly accessible image URL");
            payload.put("image_url", imageUrl);
        }
        if (!request.getTargetFormats().isEmpty()) {
            JSONArray formats = new JSONArray();
            for (String format : request.getTargetFormats()) formats.add(format.toLowerCase());
            payload.put("target_formats", formats);
        }
        String raw = httpClient.post(config.getEndpoint() + path, headers(), payload.toJSONString());
        return parse(raw);
    }

    /**
     * 根据 Meshy 任务编号查询状态及可下载模型文件。
     */
    @Override
    public ThreeDResponse getResult(String taskId) {
        if (!StringUtil.hasText(taskId)) return ThreeDResponse.error("taskId must not be empty");
        if (!StringUtil.hasText(config.getApiKey()))
            return ThreeDResponse.error("apiKey must not be empty");
        String path = config.getQueryPath().replace("{taskId}", taskId);
        return parse(httpClient.get(config.getEndpoint() + path, headers()));
    }

    /**
     * 生成携带 Bearer API Key 的 JSON 请求头。
     */
    private Map<String, String> headers() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + config.getApiKey());
        headers.put("Content-Type", "application/json");
        return headers;
    }

    /**
     * 解析 Meshy 响应并归一化任务状态、错误和模型下载地址。
     */
    private ThreeDResponse parse(String raw) {
        if (!StringUtil.hasText(raw)) return ThreeDResponse.error("response is empty");
        JSONObject root;
        try {
            root = JSON.parseObject(raw);
        } catch (Exception e) {
            return ThreeDResponse.error("Invalid JSON response: " + raw);
        }
        if (root == null) return ThreeDResponse.error("Invalid JSON response");
        if (!root.containsKey("id") && (root.containsKey("error") || root.containsKey("message"))) {
            Object error = root.get("error");
            return ThreeDResponse.error(
                String.valueOf(error == null ? "MESHY_ERROR" : error), root.getString("message"));
        }
        ThreeDResponse response = new ThreeDResponse();
        response.setTaskId(root.getString("id"));
        if (response.getTaskId() == null) response.setTaskId(root.getString("result"));
        response.setStatus(mapStatus(root.getString("status")));
        JSONObject taskError = root.getJSONObject("task_error");
        if (taskError != null) {
            response.setErrorCode(taskError.getString("code"));
            response.setErrorMessage(taskError.getString("message"));
        }
        if (response.getStatus() == ThreeDTaskStatus.FAILED) response.setError(true);

        Object progress = root.get("progress");
        if (progress != null) response.putMetadata("provider.progress", progress);
        // Meshy 可在同一响应中返回多个文件格式，逐个封装为统一资产。
        JSONObject output = root.getJSONObject("output");
        if (output != null) {
            String thumbnail = output.getString("thumbnail_url");
            JSONObject modelUrls = output.getJSONObject("model_urls");
            if (modelUrls != null) {
                for (String format : modelUrls.keySet()) {
                    String url = modelUrls.getString(format);
                    if (StringUtil.hasText(url)) {
                        ThreeDAsset asset = ThreeDAsset.ofUrl(url, format);
                        asset.setThumbnailUrl(thumbnail);
                        asset.setMimeType(mimeType(format));
                        response.addAsset(asset);
                    }
                }
            }
            JSONArray textureUrls = output.getJSONArray("texture_urls");
            if (textureUrls != null) response.putMetadata("provider.textureUrls", textureUrls);
            if (thumbnail != null) response.putMetadata("provider.thumbnailUrl", thumbnail);
        }
        response.putMetadata("provider.response", root);
        return response;
    }

    /**
     * 按模型格式返回常用 MIME 类型。
     */
    private String mimeType(String format) {
        if ("glb".equalsIgnoreCase(format)) return "model/gltf-binary";
        if ("gltf".equalsIgnoreCase(format)) return "model/gltf+json";
        if ("usdz".equalsIgnoreCase(format)) return "model/vnd.usdz+zip";
        if ("stl".equalsIgnoreCase(format)) return "model/stl";
        return "application/octet-stream";
    }

    /**
     * 将 Meshy 返回的任务状态映射为框架统一状态。
     */
    private ThreeDTaskStatus mapStatus(String status) {
        if (status == null) return ThreeDTaskStatus.UNKNOWN;
        switch (status.toUpperCase()) {
            case "PENDING":
                return ThreeDTaskStatus.QUEUED;
            case "IN_PROGRESS":
                return ThreeDTaskStatus.RUNNING;
            case "SUCCEEDED":
                return ThreeDTaskStatus.SUCCEEDED;
            case "FAILED":
                return ThreeDTaskStatus.FAILED;
            case "CANCELED":
            case "CANCELLED":
                return ThreeDTaskStatus.CANCELED;
            default:
                return ThreeDTaskStatus.UNKNOWN;
        }
    }
}
