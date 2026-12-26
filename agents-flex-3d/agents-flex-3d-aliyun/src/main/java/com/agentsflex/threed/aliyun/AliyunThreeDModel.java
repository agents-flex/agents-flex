package com.agentsflex.threed.aliyun;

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

import java.util.HashMap;
import java.util.Map;

/**
 * 阿里云百炼 Model Studio Tripo 3D 生成服务适配器。
 */
public class AliyunThreeDModel extends BaseThreeDModel<AliyunThreeDModelConfig> {
    /**
     * 执行异步任务提交和结果查询的 HTTP 客户端。
     */
    private final AgentsFlexHttpClient httpClient;

    /**
     * 使用默认 HTTP 客户端创建阿里云 3D 模型适配器。
     */
    public AliyunThreeDModel(AliyunThreeDModelConfig config) {
        this(config, AgentsFlexHttpClient.getDefault());
    }

    /**
     * 使用指定 HTTP 客户端创建适配器，便于测试替换网络调用。
     */
    AliyunThreeDModel(AliyunThreeDModelConfig config, AgentsFlexHttpClient httpClient) {
        super(config);
        if (httpClient == null) throw new IllegalArgumentException("httpClient must not be null");
        this.httpClient = httpClient;
    }

    /**
     * 将统一请求转换为百炼 Tripo 参数并提交异步生成任务。
     */
    @Override
    protected ThreeDResponse doGenerate(
        GenerateThreeDRequest request, ThreeDGenerationMode mode, String model) {
        String configurationError = validateConfiguration();
        if (configurationError != null) return ThreeDResponse.error(configurationError);
        if (!StringUtil.hasText(request.getPrompt()) && mode == ThreeDGenerationMode.TEXT_TO_3D) {
            return ThreeDResponse.error("prompt must not be empty for text-to-3D");
        }
        if (request.getTargetFormats().size() > 1)
            return ThreeDResponse.error("Aliyun Tripo accepts one target format per task");
        if (!request.getTargetFormats().isEmpty()) {
            String format = request.getTargetFormats().get(0);
            if (!"GLB".equalsIgnoreCase(format) && !"FBX".equalsIgnoreCase(format)) {
                return ThreeDResponse.error("Aliyun Tripo supports GLB and FBX output formats");
            }
            if ("FBX".equalsIgnoreCase(format)
                && !AliyunThreeDModels.TRIPO_H3_1.equalsIgnoreCase(model)) {
                return ThreeDResponse.error("FBX output requires model " + AliyunThreeDModels.TRIPO_H3_1);
            }
        }
        // 根据统一生成模式构造服务商 input 字段，图片类模式只传服务商支持的可访问 URL。
        JSONObject input = new JSONObject();
        if (mode == ThreeDGenerationMode.TEXT_TO_3D) {
            input.put("prompt", request.getPrompt());
        } else if (mode == ThreeDGenerationMode.IMAGE_TO_3D) {
            String url =
                imageUrl(
                    request.getReferenceImage() != null
                        ? request.getReferenceImage()
                        : request.getReferenceImages().get(0));
            if (!StringUtil.hasText(url))
                return ThreeDResponse.error("Aliyun Tripo requires a publicly accessible image URL");
            input.put("image", url);
        } else {
            JSONArray images = new JSONArray();
            int count =
                request.getReferenceImages().size() + (request.getReferenceImage() == null ? 0 : 1);
            if (count < 2 || count > 4)
                return ThreeDResponse.error("Aliyun Tripo multi-view requires 2 to 4 images");
            for (int i = 0; i < 4; i++) {
                Image image =
                    i < request.getReferenceImages().size()
                        ? request.getReferenceImages().get(i)
                        : (i == request.getReferenceImages().size() ? request.getReferenceImage() : null);
                if (image == null) {
                    images.add(new JSONObject());
                } else {
                    String url = imageUrl(image);
                    if (!StringUtil.hasText(url))
                        return ThreeDResponse.error("Aliyun Tripo requires publicly accessible image URLs");
                    JSONObject item = new JSONObject();
                    item.put("type", imageType(image));
                    item.put("file_token", url);
                    images.add(item);
                }
            }
            input.put("images", images);
        }

        // 通用选项先铺入请求，再设置标准字段，避免扩展参数覆盖核心模型和输入结构。
        JSONObject payload = new JSONObject();
        payload.putAll(request.getOptions());
        payload.put("model", model);
        payload.put("input", input);
        JSONObject parameters = new JSONObject();
        if (request.getTexture() != null) parameters.put("texture", request.getTexture());
        if (request.getPbr() != null) parameters.put("pbr", request.getPbr());
        if (request.getNegativePrompt() != null)
            parameters.put("negative_prompt", request.getNegativePrompt());
        if (request.getSeed() != null) parameters.put("model_seed", request.getSeed());
        if (request.getPolygonCount() != null) parameters.put("face_limit", request.getPolygonCount());
        if (!request.getTargetFormats().isEmpty())
            parameters.put("quad", "FBX".equalsIgnoreCase(request.getTargetFormats().get(0)));
        for (Map.Entry<String, Object> option : request.getOptions().entrySet()) {
            parameters.put(option.getKey(), option.getValue());
        }
        if (!parameters.isEmpty()) payload.put("parameters", parameters);

        // 百炼通过专用异步请求头返回任务编号，后续由 getResult 查询结果。
        String raw = httpClient.post(config.getFullUrl(), headers(true), payload.toJSONString());
        return parse(raw);
    }

    /**
     * 根据百炼任务编号查询生成进度和模型资产。
     */
    @Override
    public ThreeDResponse getResult(String taskId) {
        if (!StringUtil.hasText(taskId)) return ThreeDResponse.error("taskId must not be empty");
        String configurationError = validateConfiguration();
        if (configurationError != null) return ThreeDResponse.error(configurationError);
        String path = config.getQueryPath().replace("{taskId}", taskId);
        return parse(httpClient.get(config.getEndpoint() + path, headers(false)));
    }

    /**
     * 校验百炼 API Key 和业务空间 ID 是否已配置。
     */
    private String validateConfiguration() {
        if (!StringUtil.hasText(config.getApiKey())) return "apiKey must not be empty";
        if (!StringUtil.hasText(config.getWorkspaceId()))
            return "workspaceId must not be empty for Aliyun Model Studio 3D API";
        return null;
    }

    /**
     * 构造百炼请求头，并按任务提交请求决定是否声明异步执行。
     */
    private Map<String, String> headers(boolean async) {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + config.getApiKey());
        headers.put("Content-Type", "application/json");
        if (async) headers.put("X-DashScope-Async", "enable");
        return headers;
    }

    /**
     * 从参考图片中提取服务商要求的远程图片地址。
     */
    private String imageUrl(Image image) {
        return image == null ? null : image.getUrl();
    }

    /**
     * 根据 MIME 类型推断百炼多视图接口所需的图片类型。
     */
    private String imageType(Image image) {
        String mimeType = image.getMimeType();
        return mimeType != null && mimeType.toLowerCase().contains("jpeg") ? "jpeg" : "png";
    }

    /**
     * 解析百炼 JSON 响应并归一化任务状态、错误和模型资产。
     */
    private ThreeDResponse parse(String raw) {
        if (!StringUtil.hasText(raw)) return ThreeDResponse.error("response is empty");
        JSONObject root;
        try {
            root = JSON.parseObject(raw);
        } catch (Exception e) {
            return ThreeDResponse.error("Invalid JSON response: " + raw);
        }
        JSONObject output = root.getJSONObject("output");
        String code = root.getString("code");
        String message = root.getString("message");
        if (output == null)
            return ThreeDResponse.error(
                code, message == null ? "Provider response did not contain output" : message);

        ThreeDResponse response = new ThreeDResponse();
        response.setTaskId(output.getString("task_id"));
        response.setStatus(mapStatus(output.getString("task_status")));
        response.setErrorCode(output.getString("code") != null ? output.getString("code") : code);
        response.setErrorMessage(
            output.getString("message") != null ? output.getString("message") : message);
        if (response.getStatus() == ThreeDTaskStatus.FAILED) response.setError(true);
        // 一个任务可能返回多个格式或阶段结果，逐项提取模型并保留原始结果元数据。
        JSONArray results = output.getJSONArray("results");
        if (results != null) {
            for (int i = 0; i < results.size(); i++) {
                JSONObject result = results.getJSONObject(i);
                String modelUrl = result.getString("pbr_model_url");
                if (!StringUtil.hasText(modelUrl)) modelUrl = result.getString("base_model_url");
                if (!StringUtil.hasText(modelUrl)) modelUrl = result.getString("model_url");
                addAsset(
                    response, modelUrl, formatFromUrl(modelUrl), result.getString("rendered_image_url"));
                response.putMetadata("provider.result." + i, result);
            }
        }
        if (root.containsKey("usage")) response.putMetadata("usage", root.get("usage"));
        if (root.containsKey("request_id")) response.putMetadata("requestId", root.get("request_id"));
        response.putMetadata("provider.response", root);
        return response;
    }

    /**
     * 将有效模型下载地址封装为统一资产，并关联预览图信息。
     */
    private void addAsset(ThreeDResponse response, String url, String format, String thumbnailUrl) {
        if (!StringUtil.hasText(url)) return;
        ThreeDAsset asset = ThreeDAsset.ofUrl(url, format);
        asset.setMimeType(
            "fbx".equalsIgnoreCase(format) ? "application/octet-stream" : "model/gltf-binary");
        asset.setThumbnailUrl(thumbnailUrl);
        response.addAsset(asset);
    }

    /**
     * 从下载地址后缀推断模型格式，忽略查询参数。
     */
    private String formatFromUrl(String url) {
        if (url != null) {
            String path = url.split("\\?", 2)[0].toLowerCase();
            if (path.endsWith(".fbx")) return "fbx";
            if (path.endsWith(".obj")) return "obj";
            if (path.endsWith(".stl")) return "stl";
        }
        return "glb";
    }

    /**
     * 将百炼任务状态映射为框架统一状态。
     */
    private ThreeDTaskStatus mapStatus(String value) {
        if (value == null) return ThreeDTaskStatus.UNKNOWN;
        switch (value.toUpperCase()) {
            case "PENDING":
                return ThreeDTaskStatus.QUEUED;
            case "RUNNING":
                return ThreeDTaskStatus.RUNNING;
            case "SUCCEEDED":
                return ThreeDTaskStatus.SUCCEEDED;
            case "FAILED":
                return ThreeDTaskStatus.FAILED;
            case "CANCELED":
                return ThreeDTaskStatus.CANCELED;
            default:
                return ThreeDTaskStatus.UNKNOWN;
        }
    }
}
