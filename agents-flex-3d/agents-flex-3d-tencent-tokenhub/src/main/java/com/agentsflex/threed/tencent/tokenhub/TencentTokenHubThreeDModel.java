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
import java.util.Locale;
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
            payload.put("result_format", request.getTargetFormats().get(0).toUpperCase(Locale.ROOT));
        }
        payload.putAll(request.getOptions());
        // viewTypes 仅用于在本地组装多视图列表，不能作为额外参数发往服务端。
        payload.remove("viewTypes");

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
            int offset = request.getReferenceImage() == null ? 0 : 1;
            for (int i = 1; i < count; i++) {
                Image image = request.getReferenceImages().get(i - offset);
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
        ThreeDResponse submitted = parse(
            httpClient.post(
                config.getEndpoint() + config.getRequestPath(), headers(), payload.toJSONString()));
        if (!submitted.isTerminal() && !StringUtil.hasText(submitted.getTaskId())) {
            return ThreeDResponse.error("TokenHub did not return a task id");
        }
        return submitted;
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
        ThreeDResponse response = parse(
            httpClient.post(
                config.getEndpoint() + config.getQueryPath(), headers(), payload.toJSONString()));
        // 真实查询响应只包含本次调用的 request_id，后续轮询必须继续使用提交时的任务编号。
        if (!StringUtil.hasText(response.getTaskId())) response.setTaskId(taskId);
        return response;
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
            return ThreeDResponse.error("Invalid JSON response");
        }
        if (root == null) return ThreeDResponse.error("Invalid JSON response");
        String code = root.getString("code");
        if (StringUtil.hasText(code) && !"0".equals(code)) {
            String message = root.getString("message");
            return ThreeDResponse.error(
                code, StringUtil.hasText(message) ? message : "Tencent TokenHub request failed");
        }
        // data 可能是扁平结果数组，也可能是包装任务状态和 result_files 的对象。
        Object data = root.get("data");
        JSONObject details = data instanceof JSONObject ? (JSONObject) data : root;
        ThreeDResponse response = new ThreeDResponse();
        response.setTaskId(root.getString("id"));
        if (!StringUtil.hasText(response.getTaskId())) {
            response.setTaskId(root.getString("task_id"));
        }
        if (StringUtil.hasText(details.getString("task_id"))) {
            response.setTaskId(details.getString("task_id"));
        }
        String status = root.getString("status");
        response.setStatus(mapStatus(status == null ? details.getString("status") : status));
        response.setErrorCode(details.getString("error_code"));
        response.setErrorMessage(details.getString("error_message"));
        Object error = root.get("error");
        if (error instanceof JSONObject) {
            response.setErrorCode(((JSONObject) error).getString("code"));
            response.setErrorMessage(((JSONObject) error).getString("message"));
            response.setStatus(ThreeDTaskStatus.FAILED);
        } else if (error instanceof String && StringUtil.hasText((String) error)) {
            response.setErrorMessage((String) error);
            response.setStatus(ThreeDTaskStatus.FAILED);
        }
        if (response.getStatus() == ThreeDTaskStatus.FAILED) response.setError(true);
        JSONArray results = data instanceof JSONArray ? (JSONArray) data : details.getJSONArray("result_files");
        if (results != null) {
            for (int i = 0; i < results.size(); i++) {
                if (!(results.get(i) instanceof JSONObject)) continue;
                JSONObject result = results.getJSONObject(i);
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
        // 成功任务必须包含可下载的文件，避免调用方将空响应当作有效模型。
        if (response.getStatus() == ThreeDTaskStatus.SUCCEEDED && response.getAssets().isEmpty()) {
            response.setStatus(ThreeDTaskStatus.FAILED);
            response.setError(true);
            response.setErrorMessage("TokenHub completed without result files");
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
        switch (status.toUpperCase(Locale.ROOT)) {
            case "SUBMITTED":
                return ThreeDTaskStatus.SUBMITTED;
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
