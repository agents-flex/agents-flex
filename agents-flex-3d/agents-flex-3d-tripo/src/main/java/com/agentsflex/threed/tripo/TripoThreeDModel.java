package com.agentsflex.threed.tripo;

import com.agentsflex.core.model.client.AgentsFlexHttpClient;
import com.agentsflex.core.model.image.Image;
import com.agentsflex.core.model.threed.BaseThreeDModel;
import com.agentsflex.core.model.threed.GenerateThreeDRequest;
import com.agentsflex.core.model.threed.ThreeDGenerationMode;
import com.agentsflex.core.model.threed.ThreeDResponse;
import com.agentsflex.core.util.StringUtil;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 直连 Tripo 官方 v3 API 的异步生成适配器。根据输入选择文本、单图或多视图端点。
 */
public class TripoThreeDModel extends BaseThreeDModel<TripoThreeDModelConfig> {
    /**
     * 统一负责图片上传、任务提交和轮询的客户端，模型文件由资产对象按需下载。
     */
    private final AgentsFlexHttpClient httpClient;

    /**
     * 使用默认 HTTP 客户端创建适配器。配置中的密钥应来自 Tripo 开发者平台。
     */
    public TripoThreeDModel(TripoThreeDModelConfig config) {
        this(config, AgentsFlexHttpClient.getDefault());
    }

    /**
     * 注入 HTTP 客户端，便于在不消耗平台额度的情况下验证协议。
     */
    TripoThreeDModel(TripoThreeDModelConfig config, AgentsFlexHttpClient httpClient) {
        super(config);
        if (httpClient == null) throw new IllegalArgumentException("httpClient must not be null");
        this.httpClient = httpClient;
    }

    /**
     * 校验模型及生成选项，按服务端要求准备参考图，返回异步任务回执或具体的失败原因。
     */
    @Override
    protected ThreeDResponse doGenerate(
        GenerateThreeDRequest request, ThreeDGenerationMode mode, String model) {
        if (!StringUtil.hasText(config.getApiKey())) return ThreeDResponse.error("apiKey must not be empty");
        String error = validate(request, mode, model);
        if (error != null) return ThreeDResponse.error(error);

        JSONObject payload = new JSONObject();
        payload.put("model", model);
        if (request.getSeed() != null) payload.put("model_seed", request.getSeed());
        if (request.getPolygonCount() != null) payload.put("face_limit", request.getPolygonCount());
        if (request.getTexture() != null) payload.put("texture", request.getTexture());
        if (request.getPbr() != null) payload.put("pbr", request.getPbr());
        // 服务端默认启用 PBR，若只关闭纹理却不同时关闭 PBR，服务端会再次开启纹理。
        if (Boolean.FALSE.equals(request.getTexture())) payload.put("pbr", false);
        copyOptions(request, payload, mode);

        // Tripo v3 将生成操作放在 URL 中，不能使用旧版的 type 和 model_version 请求字段。
        String operation;
        if (mode == ThreeDGenerationMode.TEXT_TO_3D) {
            operation = "text-to-model";
            payload.put("prompt", request.getPrompt());
            if (StringUtil.hasText(request.getNegativePrompt())) {
                payload.put("negative_prompt", request.getNegativePrompt());
            }
        } else {
            operation = mode == ThreeDGenerationMode.IMAGE_TO_3D ? "image-to-model" : "multiview-to-model";
            ThreeDResponse failure = attachImages(request, payload, mode);
            if (failure != null) return failure;
        }
        String url = config.getFullUrl().replace("{operation}", operation);
        Map<String, String> headers = new HashMap<>(headers());
        headers.put("Content-Type", "application/json");
        return TripoResponseParser.task(httpClient.post(url, headers, payload.toJSONString()), null);
    }

    /**
     * 在上传之前检查输入和互斥参数。目标格式只用于检查生成能力，不会隐式追加计费转换任务。
     */
    private String validate(GenerateThreeDRequest request, ThreeDGenerationMode mode, String model) {
        if (mode == ThreeDGenerationMode.TEXT_TO_3D) {
            if (!StringUtil.hasText(request.getPrompt()) || request.getPrompt().length() > 1024) {
                return "Tripo requires a prompt of 1 to 1024 characters";
            }
            if (request.getNegativePrompt() != null && request.getNegativePrompt().length() > 255) {
                return "Tripo negative_prompt exceeds 255 characters";
            }
        } else if (StringUtil.hasText(request.getPrompt()) || StringUtil.hasText(request.getNegativePrompt())) {
            return "Tripo image generation does not accept prompts";
        }
        if (Boolean.FALSE.equals(request.getTexture()) && Boolean.TRUE.equals(request.getPbr())) {
            return "Tripo PBR requires textures";
        }
        if (request.getPolygonCount() != null && request.getPolygonCount() <= 0) {
            return "Tripo face_limit must be positive";
        }
        // 不能将字符串 "true" 视为布尔值，否则面数和输出格式校验会与平台行为不一致。
        for (String key : new String[]{"quad", "smart_low_poly", "generate_parts", "upscale"}) {
            Object option = request.getOption(key);
            if (option != null && !(option instanceof Boolean)) {
                return "Tripo " + key + " must be a boolean";
            }
        }
        boolean quad = Boolean.TRUE.equals(request.getOption("quad"));
        boolean lowPoly = Boolean.TRUE.equals(request.getOption("smart_low_poly"));
        if (TripoThreeDModels.P1.equals(model) && quad) {
            return "Tripo P1 does not support quad";
        }
        if ((TripoThreeDModels.P1.equals(model) || TripoThreeDModels.P2.equals(model))
            && (lowPoly || Boolean.TRUE.equals(request.getOption("generate_parts")))) {
            return "Tripo P series does not support smart_low_poly or generate_parts";
        }
        if (TripoThreeDModels.H3_5.equals(model) && (quad || lowPoly)) {
            return "Tripo H3.5 does not support quad or smart_low_poly";
        }
        if (Boolean.TRUE.equals(request.getOption("upscale")) && !TripoThreeDModels.H3_5.equals(model)) {
            return "Tripo upscale requires H3.5";
        }
        if (Boolean.TRUE.equals(request.getOption("generate_parts"))
            && (quad || lowPoly || !Boolean.FALSE.equals(request.getTexture()))) {
            return "Tripo generate_parts requires texture=false without quad or smart_low_poly";
        }
        if (request.getPolygonCount() != null && !validFaceLimit(request, model, quad, lowPoly)) {
            return "Tripo face_limit out of range for the selected model and topology";
        }
        List<String> formats = request.getTargetFormats();
        String expected = quad ? "FBX" : "GLB";
        if (formats.size() > 1 || (!formats.isEmpty() && !expected.equalsIgnoreCase(formats.get(0)))) {
            return "Tripo generation with the selected options requires " + expected + " output";
        }
        return null;
    }

    /**
     * 面数范围取决于模型版本、网格拓扑和几何精度。未收录的新版本交给服务端校验。
     */
    private boolean validFaceLimit(GenerateThreeDRequest request, String model, boolean quad, boolean lowPoly) {
        int count = request.getPolygonCount();
        if (TripoThreeDModels.P1.equals(model)) return count >= 50 && count <= 20000;
        if (TripoThreeDModels.P2.equals(model)) return count >= 48 && count <= (quad ? 25000 : 50000);
        boolean detailed = "detailed".equals(request.getOption("geometry_quality"));
        if (TripoThreeDModels.H3_5.equals(model)) return count <= (detailed ? 5_000_000 : 2_000_000);
        if (TripoThreeDModels.H3_1.equals(model) || TripoThreeDModels.H3_0.equals(model)) {
            if (lowPoly) return count >= 500 && count <= (quad ? 10000 : 20000);
            if (quad) return count <= 150000;
            if (detailed) return count <= 2_000_000;
            return count <= (TripoThreeDModels.H3_1.equals(model) ? 1_500_000 : 1_000_000);
        }
        return true;
    }

    /**
     * 仅传递生成端点认识的扩展字段，防止 options 覆写模型、文件、提示词和统一请求参数。
     */
    private void copyOptions(GenerateThreeDRequest request, JSONObject payload, ThreeDGenerationMode mode) {
        for (String key : new String[]{"image_seed", "texture_seed", "texture_quality", "texture_version",
            "geometry_quality", "auto_size", "quad", "smart_low_poly", "generate_parts", "compress",
            "export_orientation", "export_uv", "upscale", "delight", "orientation", "texture_alignment",
            "enable_image_autofix"}) {
            if ("image_seed".equals(key) && mode != ThreeDGenerationMode.TEXT_TO_3D) continue;
            if ("enable_image_autofix".equals(key) && mode != ThreeDGenerationMode.IMAGE_TO_3D) continue;
            if (mode == ThreeDGenerationMode.TEXT_TO_3D
                && ("orientation".equals(key) || "texture_alignment".equals(key))) continue;
            Object value = request.getOption(key);
            if (value instanceof String || value instanceof Number || value instanceof Boolean) {
                payload.put(key, value);
            }
        }
    }

    /**
     * 合并单图属性和图片列表。单图 input 接收字符串，多视图 inputs 的每个对象只有一个方向键。
     * 先按索引确定视角再忽略空位，避免缺少左侧图时将背面误当成左侧。
     */
    private ThreeDResponse attachImages(
        GenerateThreeDRequest request, JSONObject payload, ThreeDGenerationMode mode) {
        List<Image> images = new ArrayList<>();
        if (request.getReferenceImage() != null) images.add(request.getReferenceImage());
        images.addAll(request.getReferenceImages());
        if (images.size() > 4 || images.get(0) == null) {
            return ThreeDResponse.error("Tripo requires a front image and accepts at most four views");
        }
        if (mode == ThreeDGenerationMode.IMAGE_TO_3D) {
            return attachImage(images.get(0), payload, "input");
        }
        if (images.stream().filter(i -> i != null).count() < 2) {
            return ThreeDResponse.error("Tripo multiview requires at least two images");
        }

        String[] views = {"front", "left", "back", "right"};
        JSONArray inputs = new JSONArray();
        for (int i = 0; i < images.size(); i++) {
            Image image = images.get(i);
            if (image == null) continue;
            JSONObject view = new JSONObject();
            ThreeDResponse failure = attachImage(image, view, views[i]);
            if (failure != null) return failure;
            inputs.add(view);
        }
        payload.put("inputs", inputs);
        return null;
    }

    /**
     * 将公网 URL 或上传后取得的文件令牌直接写入指定字段，上传失败时中止任务创建。
     */
    private ThreeDResponse attachImage(Image image, JSONObject target, String key) {
        if (StringUtil.hasText(image.getUrl())) {
            // 公网图片由 Tripo 直接读取，避免本地下载和向图片主机发送平台密钥。
            if (!TripoResponseParser.isHttpUrl(image.getUrl())) {
                return ThreeDResponse.error("Tripo requires an HTTP(S) reference image URL");
            }
            target.put(key, image.getUrl());
            return null;
        }

        byte[] bytes = image.getBytes();
        if ((bytes == null || bytes.length == 0) && StringUtil.hasText(image.getB64Json())) {
            try {
                bytes = Base64.getDecoder().decode(image.getB64Json());
            } catch (IllegalArgumentException e) {
                return ThreeDResponse.error("Invalid Base64 image");
            }
        }
        if (bytes == null || bytes.length == 0 || bytes.length > 20 * 1024 * 1024) {
            return ThreeDResponse.error("Tripo requires a non-empty image of at most 20 MB");
        }
        String suffix = imageSuffix(bytes);
        if (suffix == null) return ThreeDResponse.error("Tripo file upload requires JPEG or PNG");

        String raw;
        try {
            // 框架对 byte[] 默认使用字段名作为文件名，临时文件可让上传接口识别扩展名。
            Path path = Files.createTempFile("tripo-", suffix);
            try {
                Files.write(path, bytes);
                raw = httpClient.multipartString(config.getEndpoint() + config.getUploadPath(),
                    headers(), Collections.singletonMap("file", path.toFile()));
            } finally {
                Files.deleteIfExists(path);
            }
        } catch (IOException e) {
            return ThreeDResponse.error("Cannot prepare Tripo image upload");
        }
        JSONObject root = TripoResponseParser.parse(raw);
        ThreeDResponse error = TripoResponseParser.requestError(root);
        if (error != null) return error;
        String token = root.getJSONObject("data").getString("file_token");
        if (!StringUtil.hasText(token)) return ThreeDResponse.error("Missing Tripo file_token");
        target.put(key, token);
        return null;
    }

    /**
     * 根据文件头选择上传后缀，避免将错误页面或未知文件当成图片上传。
     */
    private String imageSuffix(byte[] bytes) {
        if (bytes.length >= 3 && bytes[0] == (byte) 0xff && bytes[1] == (byte) 0xd8
            && bytes[2] == (byte) 0xff) return ".jpg";
        if (bytes.length >= 8 && bytes[0] == (byte) 0x89 && bytes[1] == 'P'
            && bytes[2] == 'N' && bytes[3] == 'G' && bytes[4] == 13 && bytes[5] == 10
            && bytes[6] == 26 && bytes[7] == 10) return ".png";
        return null;
    }

    /**
     * 按任务编号读取进度或模型链接。编号只允许单个路径段，不能改变查询地址。
     */
    @Override
    public ThreeDResponse getResult(String taskId) {
        if (!StringUtil.hasText(config.getApiKey())) return ThreeDResponse.error("apiKey must not be empty");
        if (!StringUtil.hasText(taskId) || !taskId.matches("[a-zA-Z0-9_-]+")) {
            return ThreeDResponse.error("Invalid Tripo task id");
        }
        String path = config.getQueryPath().replace("{taskId}", taskId);
        return TripoResponseParser.task(httpClient.get(config.getEndpoint() + path, headers()), taskId);
    }

    /**
     * 上传和查询仅指定 Bearer 鉴权，上传表单的 Content-Type 和边界由客户端生成。
     */
    private Map<String, String> headers() {
        return Collections.singletonMap("Authorization", "Bearer " + config.getApiKey());
    }
}
