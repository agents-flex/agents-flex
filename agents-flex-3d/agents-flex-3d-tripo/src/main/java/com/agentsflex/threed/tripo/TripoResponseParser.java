package com.agentsflex.threed.tripo;

import com.agentsflex.core.model.threed.ThreeDAsset;
import com.agentsflex.core.model.threed.ThreeDResponse;
import com.agentsflex.core.model.threed.ThreeDTaskStatus;
import com.agentsflex.core.util.StringUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONException;
import com.alibaba.fastjson2.JSONObject;

import java.net.URI;
import java.util.Locale;

/**
 * 解析 Tripo v3 的通用响应结构，分别处理请求错误、异步任务状态和资产有效期。
 */
final class TripoResponseParser {
    /**
     * 解析器没有跨请求状态，所有方法均可直接调用。
     */
    private TripoResponseParser() {
    }

    /**
     * 解析上传或任务响应。非 JSON 错误页不回显给调用方，避免暴露临时地址。
     */
    static JSONObject parse(String raw) {
        if (!StringUtil.hasText(raw)) return null;
        try {
            return JSON.parseObject(raw);
        } catch (JSONException e) {
            return null;
        }
    }

    /**
     * 校验请求级错误码和数据对象。返回空值表示可以继续读取 data 中的业务结果。
     */
    static ThreeDResponse requestError(JSONObject root) {
        if (root == null) return ThreeDResponse.error("Invalid Tripo JSON response");
        String code = root.getString("code");
        if (!"0".equals(code) || "error".equals(root.getString("status"))) {
            String message = root.getString("message");
            ThreeDResponse error = ThreeDResponse.error(
                code, StringUtil.hasText(message) ? message : "Tripo request failed");
            error.putMetadata("provider.response", root);
            return error;
        }
        if (!(root.get("data") instanceof JSONObject)) {
            return ThreeDResponse.error("Missing Tripo response data");
        }
        return null;
    }

    /**
     * 创建时要求返回任务编号，轮询时允许省略编号，但拒绝与所查任务不一致的响应。
     */
    static ThreeDResponse task(String raw, String taskId) {
        JSONObject root = parse(raw);
        ThreeDResponse response = requestError(root);
        if (response != null) {
            response.setTaskId(taskId);
            return response;
        }
        JSONObject data = root.getJSONObject("data");
        response = new ThreeDResponse();
        response.putMetadata("provider.response", root);
        String id = data.getString("task_id");
        response.setTaskId(taskId == null ? id : taskId);
        if (taskId != null && StringUtil.hasText(id) && !taskId.equals(id)) {
            return fail(response, null, "Tripo returned a different task id");
        }

        // 顶层 success 只代表请求成功。部分创建回执只返回编号，尚无任务状态。
        String status = data.getString("status");
        if (data.get("progress") instanceof Number) response.setProgress(data.getInteger("progress"));
        if (!StringUtil.hasText(status)) {
            if (taskId != null) return fail(response, null, "Missing Tripo task status");
            response.setStatus(ThreeDTaskStatus.SUBMITTED);
        } else {
            switch (status.toLowerCase(Locale.ROOT)) {
                case "queued":
                    response.setStatus(ThreeDTaskStatus.QUEUED);
                    break;
                case "running":
                    response.setStatus(ThreeDTaskStatus.RUNNING);
                    break;
                case "success":
                    return completed(response, data);
                case "cancelled":
                case "canceled":
                    response.setStatus(ThreeDTaskStatus.CANCELED);
                    break;
                case "banned":
                case "expired":
                case "failed":
                    String message = data.getString("error_message");
                    return fail(response, data.getString("error_code"),
                        StringUtil.hasText(message) ? message : "Tripo task " + status);
                default:
                    // 保留暂时无法识别的非终态，由框架在配置的超时时间内继续查询。
                    response.setStatus(ThreeDTaskStatus.UNKNOWN);
            }
        }
        if (!StringUtil.hasText(response.getTaskId())) {
            return fail(response, null, "Missing Tripo task id");
        }
        return response;
    }

    /**
     * 提取模型及预览图，文件过期或没有可下载的模型时返回明确错误，并保留原始任务元数据。
     */
    private static ThreeDResponse completed(ThreeDResponse response, JSONObject data) {
        if (Boolean.TRUE.equals(data.get("files_expired"))) {
            return fail(response, "FILES_EXPIRED", "Tripo model files have expired");
        }
        if (!(data.get("output") instanceof JSONObject)) {
            return fail(response, null, "Missing Tripo task output");
        }
        JSONObject output = data.getJSONObject("output");
        String url = output.getString("model_url");
        if (!isHttpUrl(url)) return fail(response, null, "Invalid Tripo model_url");
        // 签名参数可能含有扩展名，判断文件格式时只看路径，下载则保留完整 URL。
        String path = URI.create(url).getPath();
        int dot = path.lastIndexOf('.');
        String format = dot > path.lastIndexOf('/') && dot + 1 < path.length()
            ? path.substring(dot + 1).toLowerCase(Locale.ROOT) : null;
        ThreeDAsset asset = ThreeDAsset.ofUrl(url, format);
        asset.setMimeType("glb".equals(format) ? "model/gltf-binary" : "application/octet-stream");
        String preview = output.getString("rendered_image_url");
        if (isHttpUrl(preview)) asset.setThumbnailUrl(preview);
        response.addAsset(asset);
        response.setStatus(ThreeDTaskStatus.SUCCEEDED);
        return response;
    }

    /**
     * 检查输入图片与输出模型是否为带主机名的 HTTP 或 HTTPS 地址。
     */
    static boolean isHttpUrl(String url) {
        if (!StringUtil.hasText(url)) return false;
        try {
            URI uri = URI.create(url);
            return uri.getHost() != null && ("https".equalsIgnoreCase(uri.getScheme())
                || "http".equalsIgnoreCase(uri.getScheme()));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * 在原响应中记录失败原因，保留任务编号、进度和服务端返回的诊断信息。
     */
    private static ThreeDResponse fail(ThreeDResponse response, String code, String message) {
        response.setError(true);
        response.setStatus(ThreeDTaskStatus.FAILED);
        response.setErrorCode(code);
        response.setErrorMessage(message);
        return response;
    }
}
