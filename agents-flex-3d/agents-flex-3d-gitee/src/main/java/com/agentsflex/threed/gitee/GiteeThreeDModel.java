package com.agentsflex.threed.gitee;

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
import com.alibaba.fastjson2.JSONObject;

import java.net.URI;
import java.util.Base64;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Gitee AI 模力方舟图生 3D 适配器。三个模型共用异步端点，表单参数按模型分别构建。
 */
public class GiteeThreeDModel extends BaseThreeDModel<GiteeThreeDModelConfig> {
    /**
     * 下载参考图、上传表单和查询任务所使用的 HTTP 客户端。
     */
    private final AgentsFlexHttpClient httpClient;

    /**
     * 使用框架默认 HTTP 客户端创建适配器，模型和轮询策略由配置提供。
     */
    public GiteeThreeDModel(GiteeThreeDModelConfig config) {
        this(config, AgentsFlexHttpClient.getDefault());
    }

    /**
     * 注入指定客户端，以便单元测试独立验证图片下载、提交和查询协议。
     */
    GiteeThreeDModel(GiteeThreeDModelConfig config, AgentsFlexHttpClient httpClient) {
        super(config);
        if (httpClient == null) throw new IllegalArgumentException("httpClient must not be null");
        this.httpClient = httpClient;
    }

    /**
     * 校验输入模式和输出格式，将单张参考图以二进制表单字段提交给所选模型。
     */
    @Override
    protected ThreeDResponse doGenerate(
        GenerateThreeDRequest request, ThreeDGenerationMode mode, String model) {
        if (!StringUtil.hasText(config.getApiKey())) return ThreeDResponse.error("apiKey must not be empty");
        if (mode != ThreeDGenerationMode.IMAGE_TO_3D) {
            return ThreeDResponse.error("Gitee 3D API supports image-to-3D only");
        }
        if (request.getTargetFormats().size() > 1) {
            return ThreeDResponse.error("Gitee 3D API accepts one output type per task");
        }

        if (StringUtil.hasText(request.getPrompt()) || StringUtil.hasText(request.getNegativePrompt())
            || request.getPbr() != null || request.getPolygonCount() != null) {
            return ThreeDResponse.error("Gitee image-to-3D does not accept prompts, PBR or polygon count");
        }
        if (request.getTexture() != null && !GiteeThreeDModels.HUNYUAN_3D_2.equals(model)) {
            return ThreeDResponse.error("Only Hunyuan3D-2 accepts a texture option");
        }

        String format = request.getTargetFormats().isEmpty() ? null : request.getTargetFormats().get(0);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("model", model);
        // 官方示例中 type 固定为 glb，Hi3DGen 另用 file_format 选择实际输出格式。
        payload.put("type", "glb");
        if (request.getSeed() != null) payload.put("seed", request.getSeed());
        switch (model) {
            case GiteeThreeDModels.HUNYUAN_3D_2:
                if (format != null && !"glb".equalsIgnoreCase(format)) {
                    return ThreeDResponse.error("Hunyuan3D-2 requires GLB output");
                }
                payload.put("texture", request.getTexture() == null || request.getTexture());
                copyOptions(request, payload, "num_inference_steps", "octree_resolution", "guidance_scale");
                break;
            case GiteeThreeDModels.HI_3D_GEN:
                if (format != null && !"glb".equalsIgnoreCase(format) && !"stl".equalsIgnoreCase(format)) {
                    return ThreeDResponse.error("Hi3DGen requires GLB or STL output");
                }
                payload.put("file_format", format == null ? "glb" : format.toLowerCase(Locale.ROOT));
                break;
            case GiteeThreeDModels.IDOL:
                if (format != null && !"ply".equalsIgnoreCase(format)) {
                    return ThreeDResponse.error("Idol requires PLY output");
                }
                copyOptions(request, payload, "mode", "steps", "num_gaussians", "cfg_strength",
                    "rescale_t", "crop_margin");
                break;
            default:
                return ThreeDResponse.error("Unsupported Gitee 3D model: " + model);
        }

        // 基类已确保仅有一张参考图，可从单图属性或列表中取出。
        Image image = request.getReferenceImage() != null
            ? request.getReferenceImage() : request.getReferenceImages().get(0);
        byte[] bytes = readImageBytes(image);
        if (bytes == null || bytes.length == 0) {
            return ThreeDResponse.error("Gitee 3D API requires a readable image URL or image data");
        }
        payload.put("image", bytes);
        return parse(httpClient.multipartString(config.getFullUrl(), headers(), payload), null);
    }

    /**
     * 仅转发表单中已定义的标量选项，避免扩展参数覆盖模型标识、图片或目标格式。
     */
    private void copyOptions(GenerateThreeDRequest request, Map<String, Object> payload, String... names) {
        for (String name : names) {
            Object value = request.getOption(name);
            if (value instanceof String || value instanceof Number || value instanceof Boolean) {
                payload.put(name, value);
            }
        }
    }

    /**
     * 根据提交时获得的任务编号查询生成进度或结果，任务编号只能占用一个路径段。
     */
    @Override
    public ThreeDResponse getResult(String taskId) {
        if (!StringUtil.hasText(taskId) || !taskId.matches("[a-zA-Z0-9_-]+")) {
            return ThreeDResponse.error("Invalid Gitee task id");
        }
        if (!StringUtil.hasText(config.getApiKey())) return ThreeDResponse.error("apiKey must not be empty");
        String path = config.getQueryPath().replace("{taskId}", taskId);
        ThreeDResponse response = parse(httpClient.get(config.getEndpoint() + path, headers()), taskId);
        // 保留失败任务的编号，以便调用方在网络或解析异常后自行复查。
        if (!StringUtil.hasText(response.getTaskId())) response.setTaskId(taskId);
        return response;
    }

    /**
     * 构建仅发往模力方舟的鉴权头，表单的边界和内容类型由 HTTP 客户端生成。
     */
    private Map<String, String> headers() {
        return Collections.singletonMap("Authorization", "Bearer " + config.getApiKey());
    }

    /**
     * 按内存字节、纯 Base64、远程 URL 的顺序读取参考图。下载参考图时不携带平台密钥。
     */
    private byte[] readImageBytes(Image image) {
        if (image == null) return null;
        if (image.getBytes() != null && image.getBytes().length > 0) return image.getBytes();
        if (StringUtil.hasText(image.getB64Json())) {
            try {
                return Base64.getDecoder().decode(image.getB64Json());
            } catch (IllegalArgumentException e) {
                return null;
            }
        }
        return StringUtil.hasText(image.getUrl()) ? httpClient.getBytes(image.getUrl()) : null;
    }

    /**
     * 区分提交和轮询响应。提交需要返回任务编号，查询时允许服务端省略原任务编号。
     */
    private ThreeDResponse parse(String raw, String taskId) {
        if (!StringUtil.hasText(raw)) return ThreeDResponse.error("Empty Gitee response");
        JSONObject root;
        try {
            root = JSON.parseObject(raw);
        } catch (RuntimeException e) {
            return ThreeDResponse.error("Invalid Gitee JSON response");
        }
        if (root == null) return ThreeDResponse.error("Invalid Gitee JSON response");

        ThreeDResponse response = new ThreeDResponse();
        String id = root.getString("task_id");
        response.setTaskId(StringUtil.hasText(id) ? id : taskId);
        response.setStatus(mapStatus(root.getString("status")));
        response.setErrorCode(root.getString("error_code"));
        response.setErrorMessage(root.getString("message"));
        Object error = root.get("error");
        if (error instanceof JSONObject) {
            response.setErrorCode(((JSONObject) error).getString("code"));
            response.setErrorMessage(((JSONObject) error).getString("message"));
            response.setStatus(ThreeDTaskStatus.FAILED);
        } else if (error instanceof Number && ((Number) error).intValue() != 0
            || error instanceof String && StringUtil.hasText((String) error) && !"0".equals(error)) {
            // 实测查无此任务时平台返回数字 404；其他错误也可能采用字符串编码。
            response.setErrorCode(String.valueOf(error));
            response.setStatus(ThreeDTaskStatus.FAILED);
        }
        if (response.getStatus() == ThreeDTaskStatus.FAILED) {
            response.setError(true);
            if (!StringUtil.hasText(response.getErrorMessage())) {
                response.setErrorMessage("Gitee 3D task failed");
            }
        } else if (response.getStatus() == ThreeDTaskStatus.SUCCEEDED) {
            Object output = root.get("output");
            String url = output instanceof JSONObject ? ((JSONObject) output).getString("file_url") : null;
            ThreeDAsset asset = parseAsset(url);
            if (asset == null) return ThreeDResponse.error("Gitee success without a valid file_url");
            response.addAsset(asset);
        } else if (taskId == null && !StringUtil.hasText(id)) {
            return ThreeDResponse.error("Gitee did not return a task id");
        } else if (root.get("status") == null) {
            if (taskId != null) return ThreeDResponse.error("Gitee query did not return a status");
            response.setStatus(ThreeDTaskStatus.SUBMITTED);
        }

        // 排队期间两个时间戳都可能为 null，元数据底层的并发映射不允许写入空值。
        if (root.get("started_at") != null) {
            response.putMetadata("provider.startedAt", root.get("started_at"));
        }
        if (root.get("completed_at") != null) {
            response.putMetadata("provider.completedAt", root.get("completed_at"));
        }
        response.putMetadata("provider.response", root);
        return response;
    }

    /**
     * 从下载路径的文件名判断格式，忽略域名、签名参数和片段中的点号，保留原始签名地址。
     */
    private ThreeDAsset parseAsset(String url) {
        if (!StringUtil.hasText(url)) return null;
        URI uri;
        try {
            uri = URI.create(url);
        } catch (IllegalArgumentException e) {
            return null;
        }
        if (uri.getHost() == null || !("https".equalsIgnoreCase(uri.getScheme())
            || "http".equalsIgnoreCase(uri.getScheme()))) {
            return null;
        }
        String path = uri.getPath();
        int dot = path.lastIndexOf('.');
        String format = dot > path.lastIndexOf('/') && dot + 1 < path.length()
            ? path.substring(dot + 1).toLowerCase(Locale.ROOT) : null;
        ThreeDAsset asset = ThreeDAsset.ofUrl(url, format);
        if ("glb".equals(format)) asset.setMimeType("model/gltf-binary");
        else if ("stl".equals(format)) asset.setMimeType("model/stl");
        else asset.setMimeType("application/octet-stream");
        return asset;
    }

    /**
     * 将平台状态转换成统一生命周期，保留未知状态以便识别服务端协议变更。
     */
    private ThreeDTaskStatus mapStatus(String status) {
        if (status == null) return ThreeDTaskStatus.UNKNOWN;
        switch (status.toLowerCase(Locale.ROOT)) {
            case "submitted":
                return ThreeDTaskStatus.SUBMITTED;
            case "waiting":
            case "queued":
            case "pending":
                return ThreeDTaskStatus.QUEUED;
            case "in_progress":
            case "running":
            case "processing":
                return ThreeDTaskStatus.RUNNING;
            case "success":
            case "succeeded":
                return ThreeDTaskStatus.SUCCEEDED;
            case "failed":
                return ThreeDTaskStatus.FAILED;
            case "cancelled":
            case "canceled":
                return ThreeDTaskStatus.CANCELED;
            default:
                return ThreeDTaskStatus.UNKNOWN;
        }
    }
}
