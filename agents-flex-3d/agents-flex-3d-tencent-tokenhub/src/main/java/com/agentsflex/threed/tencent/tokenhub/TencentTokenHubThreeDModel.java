package com.agentsflex.threed.tencent.tokenhub;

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
import java.util.List;
import java.util.Map;

/**
 * 腾讯 TokenHub 混元 3D 异步任务服务适配器。
 */
public class TencentTokenHubThreeDModel extends BaseThreeDModel<TencentTokenHubThreeDModelConfig> {
    /**
     * 执行 TokenHub 任务提交和查询的 HTTP 客户端。
     */
    private final AgentsFlexHttpClient httpClient;

    /**
     * 使用默认 HTTP 客户端创建腾讯 TokenHub 适配器。
     */
    public TencentTokenHubThreeDModel(TencentTokenHubThreeDModelConfig config) {
        this(config, AgentsFlexHttpClient.getDefault());
    }

    /**
     * 使用指定 HTTP 客户端创建适配器，供测试替换网络调用。
     */
    TencentTokenHubThreeDModel(
        TencentTokenHubThreeDModelConfig config, AgentsFlexHttpClient httpClient) {
        super(config);
        if (httpClient == null) throw new IllegalArgumentException("httpClient must not be null");
        this.httpClient = httpClient;
    }

    /**
     * 将统一生成请求映射为 TokenHub 参数并提交异步任务。
     */
    @Override
    protected ThreeDResponse doGenerate(
        GenerateThreeDRequest request, ThreeDGenerationMode mode, String model) {
        if (!StringUtil.hasText(config.getApiKey()))
            return ThreeDResponse.error("apiKey must not be empty");
        // 先设置通用模型和生成参数，再针对单图或多视图模式附加图像字段。
        JSONObject payload = new JSONObject();
        payload.put("model", model);
        payload.put("prompt", request.getPrompt());
        if (StringUtil.hasText(request.getNegativePrompt()))
            payload.put("negative_prompt", request.getNegativePrompt());
        if (request.getTexture() != null)
            payload.put("generate_type", request.getTexture() ? "Normal" : "Geometry");
        if (request.getPbr() != null) payload.put("enable_pbr", request.getPbr());
        if (request.getPolygonCount() != null) payload.put("face_count", request.getPolygonCount());
        if (!request.getTargetFormats().isEmpty()) {
            if (request.getTargetFormats().size() > 1)
                return ThreeDResponse.error("Tencent TokenHub accepts one result format per task");
            payload.put("result_format", request.getTargetFormats().get(0).toUpperCase());
        }
        payload.putAll(request.getOptions());

        if (mode == ThreeDGenerationMode.IMAGE_TO_3D) {
            Image image =
                request.getReferenceImage() != null
                    ? request.getReferenceImage()
                    : request.getReferenceImages().get(0);
            String value = image.getUrlOrBase64();
            if (!StringUtil.hasText(value))
                return ThreeDResponse.error("Tencent TokenHub requires an input image URL or data");
            // data URL 需要剥离 MIME 头，仅将 Base64 内容传给 image_base64 字段。
            if (value.startsWith("data:")) {
                int comma = value.indexOf(',');
                payload.put("image_base64", comma >= 0 ? value.substring(comma + 1) : value);
            } else {
                payload.put("image_url", value);
            }
        } else if (mode == ThreeDGenerationMode.MULTIVIEW_TO_3D) {
            Object viewTypeValue = request.getOption("viewTypes");
            if (!(viewTypeValue instanceof List))
                return ThreeDResponse.error(
                    "Tencent TokenHub multi-view requires options.viewTypes in the same order as reference"
                        + " images");
            List<?> viewTypes = (List<?>) viewTypeValue;
            int count =
                request.getReferenceImages().size() + (request.getReferenceImage() == null ? 0 : 1);
            if (viewTypes.size() != count)
                return ThreeDResponse.error(
                    "options.viewTypes must contain one view type for each reference image");
            Image frontImage =
                request.getReferenceImage() != null
                    ? request.getReferenceImage()
                    : request.getReferenceImages().get(0);
            if (frontImage == null || !StringUtil.hasText(frontImage.getUrl())) {
                return ThreeDResponse.error(
                    "Tencent TokenHub multi-view requires the front view as a public image URL");
            }
            payload.put("image_url", frontImage.getUrl());
            // 多视图接口将首图作为主图，余下图片与对应 viewTypes 按索引配对。
            JSONArray views = new JSONArray();
            for (int i = 1; i < count; i++) {
                Image image =
                    i == 0 && request.getReferenceImage() != null
                        ? request.getReferenceImage()
                        : request
                        .getReferenceImages()
                        .get(i - (request.getReferenceImage() == null ? 0 : 1));
                if (image == null || !StringUtil.hasText(image.getUrl())) {
                    return ThreeDResponse.error(
                        "Tencent TokenHub multi-view requires URL images for every view");
                }
                JSONObject view = new JSONObject();
                view.put("view_type", viewTypes.get(i));
                view.put("view_image_url", image.getUrl());
                views.add(view);
            }
            payload.put("multi_view_images", views);
        }
        return parse(
            httpClient.post(
                config.getEndpoint() + config.getRequestPath(), headers(), payload.toJSONString()));
    }

    /**
     * 根据 TokenHub 任务编号查询当前状态和生成结果。
     */
    @Override
    public ThreeDResponse getResult(String taskId) {
        if (!StringUtil.hasText(taskId)) return ThreeDResponse.error("taskId must not be empty");
        if (!StringUtil.hasText(config.getApiKey()))
            return ThreeDResponse.error("apiKey must not be empty");
        JSONObject payload = new JSONObject();
        payload.put("id", taskId);
        payload.put("model", config.getModel());
        return parse(
            httpClient.post(
                config.getEndpoint() + config.getQueryPath(), headers(), payload.toJSONString()));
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
     * 解析 TokenHub 响应并归一化任务信息和生成资产。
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
        if (root.containsKey("code") && root.getIntValue("code") != 0) {
            String message = root.getString("message");
            return ThreeDResponse.error(
                String.valueOf(root.get("code")),
                message == null ? "Tencent TokenHub request failed" : message);
        }
        JSONObject dataObject = root.getJSONObject("data");
        ThreeDResponse response = new ThreeDResponse();
        response.setTaskId(root.getString("id"));
        if (response.getTaskId() == null) response.setTaskId(root.getString("task_id"));
        if (dataObject != null) {
            response.setTaskId(
                dataObject.getString("task_id") == null
                    ? response.getTaskId()
                    : dataObject.getString("task_id"));
            response.setErrorCode(dataObject.getString("error_code"));
            response.setErrorMessage(dataObject.getString("error_message"));
        }
        JSONObject error = root.getJSONObject("error");
        if (error != null) {
            response.setErrorCode(error.getString("code"));
            response.setErrorMessage(error.getString("message"));
        }
        response.setStatus(
            mapStatus(
                root.getString("status") == null && dataObject != null
                    ? dataObject.getString("status")
                    : root.getString("status")));
        if (response.getStatus() == ThreeDTaskStatus.FAILED) response.setError(true);
        // 兼容创建任务响应和查询响应中的两种结果数组结构。
        JSONArray results = root.getJSONArray("data");
        if (results == null && dataObject != null) results = dataObject.getJSONArray("result_files");
        if (results != null) {
            for (int i = 0; i < results.size(); i++) {
                JSONObject result = results.getJSONObject(i);
                if (result == null) continue;
                String url = result.getString("url");
                String format = result.getString("type");
                if (StringUtil.hasText(url)) {
                    ThreeDAsset asset = ThreeDAsset.ofUrl(url, format);
                    asset.setMimeType(
                        url.toLowerCase().contains(".zip") ? "application/zip" : mimeType(format));
                    asset.setThumbnailUrl(result.getString("preview_image_url"));
                    response.addAsset(asset);
                }
            }
        }
        response.putMetadata("provider.response", root);
        return response;
    }

    /**
     * 根据服务商格式名称返回对应 MIME 类型。
     */
    private String mimeType(String format) {
        if (format == null) return "application/octet-stream";
        if ("GLB".equalsIgnoreCase(format)) return "model/gltf-binary";
        if ("GLTF".equalsIgnoreCase(format)) return "model/gltf+json";
        if ("STL".equalsIgnoreCase(format)) return "model/stl";
        if ("USDZ".equalsIgnoreCase(format)) return "model/vnd.usdz+zip";
        return "application/octet-stream";
    }

    /**
     * 将 TokenHub 返回状态映射为框架统一任务状态。
     */
    private ThreeDTaskStatus mapStatus(String status) {
        if (status == null) return ThreeDTaskStatus.UNKNOWN;
        switch (status.toUpperCase()) {
            case "PENDING":
            case "QUEUED":
                return ThreeDTaskStatus.QUEUED;
            case "RUNNING":
            case "IN_PROGRESS":
                return ThreeDTaskStatus.RUNNING;
            case "SUCCESS":
            case "SUCCEEDED":
            case "COMPLETED":
                return ThreeDTaskStatus.SUCCEEDED;
            case "FAILED":
                return ThreeDTaskStatus.FAILED;
            case "CANCELLED":
            case "CANCELED":
                return ThreeDTaskStatus.CANCELED;
            default:
                return ThreeDTaskStatus.UNKNOWN;
        }
    }
}
