package com.agentsflex.threed.tripo;

import com.agentsflex.core.model.client.AgentsFlexHttpClient;
import com.agentsflex.core.model.image.Image;
import com.agentsflex.core.model.threed.GenerateThreeDRequest;
import com.agentsflex.core.model.threed.ThreeDResponse;
import com.agentsflex.core.model.threed.ThreeDTaskStatus;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import org.junit.Test;

import java.io.File;
import java.util.Arrays;
import java.util.Collections;
import java.util.Base64;
import java.util.Map;

import static org.junit.Assert.*;

/**
 * 使用请求记录器验证 Tripo 官方适配器的参数映射、视角顺序、响应类型和异常路径。
 */
public class TripoThreeDModelTest {
    /**
     * 每个用例独立的客户端，记录请求并阻止单元测试连接外部服务。
     */
    private final RecordingClient client = new RecordingClient();

    /**
     * 使用占位密钥的测试适配器，保留官方 URL 便于检查路由。
     */
    private final TripoThreeDModel model = createModel();

    /**
     * 创建带有非真实凭据的配置，测试中可继续调整默认模型或路径。
     */
    private TripoThreeDModel createModel() {
        TripoThreeDModelConfig config = new TripoThreeDModelConfig();
        config.setApiKey("test-key");
        return new TripoThreeDModel(config, client);
    }

    /**
     * 创建标准的文本生成请求，供校验和服务端响应测试复用。
     */
    private GenerateThreeDRequest textRequest() {
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        request.setPrompt("蓝色陶瓷杯");
        return request;
    }

    /**
     * 验证文生模型走 v3 独立端点，关闭纹理时同时关闭默认开启的 PBR。
     */
    @Test
    public void submitsTextWithStandardOptions() {
        GenerateThreeDRequest request = textRequest();
        request.setTexture(false);
        request.setPolygonCount(10000);
        request.setNegativePrompt("blurry");
        request.addOption("image_seed", 100);
        request.addOption("enable_image_autofix", true);
        request.addTargetFormat("glb");
        request.addOption("geometry_quality", "standard");
        request.addOption("model", "overridden");
        request.addOption("prompt", "ignored");
        request.addOption("input", "ignored");
        ThreeDResponse response = model.generate(request);
        assertEquals("task-1", response.getTaskId());
        assertEquals(ThreeDTaskStatus.SUBMITTED, response.getStatus());
        assertEquals("https://openapi.tripo3d.ai/v3/generation/text-to-model", client.url);
        assertEquals("Bearer test-key", client.headers.get("Authorization"));
        assertEquals("application/json", client.headers.get("Content-Type"));
        assertEquals("v3.5-20261108", client.body.getString("model"));
        assertEquals("蓝色陶瓷杯", client.body.getString("prompt"));
        assertEquals(10000, client.body.getIntValue("face_limit"));
        assertEquals("blurry", client.body.getString("negative_prompt"));
        assertEquals(100, client.body.getIntValue("image_seed"));
        assertFalse(client.body.containsKey("enable_image_autofix"));
        assertEquals(Boolean.FALSE, client.body.get("pbr"));
        assertEquals(Boolean.FALSE, client.body.get("texture"));
        assertEquals("standard", client.body.get("geometry_quality"));
        assertFalse(client.body.containsKey("input"));
        assertFalse(client.body.containsKey("type"));
    }

    /**
     * 单图从列表读取时也应使用字符串 input，保留签名参数且不向第三方发出下载请求。
     */
    @Test
    public void passesPublicImageWithoutUploading() {
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        String url = "https://images.test/example.png?expires=123&sign=abc";
        request.addReferenceImage(Image.ofUrl(url));
        request.setModel(TripoThreeDModels.P2);
        request.setSeed(42);
        request.setPbr(true);
        request.addOption("texture_seed", 123);
        assertFalse(model.generate(request).isError());
        assertEquals("https://openapi.tripo3d.ai/v3/generation/image-to-model", client.url);
        assertEquals(url, client.body.get("input"));
        assertEquals("P2-20260801", client.body.getString("model"));
        assertEquals(42, client.body.getIntValue("model_seed"));
        assertEquals(123, client.body.getIntValue("texture_seed"));
        assertTrue(client.body.getBooleanValue("pbr"));
        assertNull(client.uploaded);
    }

    /**
     * 将正面、背面放入混合输入中，缺失的左右视角不影响方向键。
     */
    @Test
    public void labelsFrontAndBackWithoutShiftingViews() {
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        request.setReferenceImage(Image.ofUrl("https://img.test/front.png"));
        request.addReferenceImage(null);
        request.addReferenceImage(Image.ofUrl("https://img.test/back.png"));
        assertFalse(model.generate(request).isError());
        assertEquals("https://openapi.tripo3d.ai/v3/generation/multiview-to-model", client.url);
        assertEquals("[{\"front\":\"https://img.test/front.png\"},{\"back\":\"https://img.test/back.png\"}]",
            client.body.getJSONArray("inputs").toJSONString());
        assertFalse(client.body.containsKey("files"));
        assertEquals(2, request.getReferenceImages().size());
    }

    /**
     * 按官方多视图示例检查完整的方向键，包括混合使用令牌和 URL 的情况。
     */
    @Test
    public void combinesUploadAndUrlsInFourViews() {
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        request.setModel(TripoThreeDModels.P1);
        request.addReferenceImage(Image.ofBytes(new byte[]{-1, -40, -1, -32}, "image/jpeg"));
        request.addReferenceImage(Image.ofUrl("https://img.test/left.jpg"));
        request.addReferenceImage(Image.ofUrl("https://img.test/back.jpg"));
        request.addReferenceImage(Image.ofUrl("https://img.test/right.jpg"));
        assertFalse(model.generate(request).isError());
        assertEquals(4, client.body.getJSONArray("inputs").size());
        assertEquals("token-1", client.body.getJSONArray("inputs").getJSONObject(0).getString("front"));
        for (int i = 1; i < 4; i++) {
            String key = Arrays.asList("front", "left", "back", "right").get(i);
            assertEquals("https://img.test/" + key + ".jpg",
                client.body.getJSONArray("inputs").getJSONObject(i).getString(key));
        }
    }

    /**
     * 验证 H 系列的精度上限与 P 系列不同，四边面模式也会改变面数范围。
     */
    @Test
    public void validatesGeometryLimitsByVersion() {
        GenerateThreeDRequest request = textRequest();
        request.setPolygonCount(2_000_001);
        assertTrue(model.generate(request).isError());
        request.addOption("geometry_quality", "detailed");
        assertFalse(model.generate(request).isError());
        request = textRequest();
        request.setModel(TripoThreeDModels.P1);
        request.setPolygonCount(49);
        assertTrue(model.generate(request).isError());
        request.setPolygonCount(50);
        assertFalse(model.generate(request).isError());
        request.addOption("quad", true);
        assertTrue(model.generate(request).isError());
        request.setModel(TripoThreeDModels.P2);
        request.setPolygonCount(25001);
        assertTrue(model.generate(request).isError());
        request.setPolygonCount(25000);
        assertFalse(model.generate(request).isError());
    }

    /**
     * 校验配置中的模型版本和四边面选项会被保留，且不会将 FBX 当成 GLB。
     */
    @Test
    public void supportsQuadOutputOnH31() {
        model.getConfig().setModel(TripoThreeDModels.H3_1);
        GenerateThreeDRequest request = textRequest();
        request.addOption("quad", true);
        request.addTargetFormat("FBX");
        assertFalse(model.generate(request).isError());
        assertEquals(TripoThreeDModels.H3_1, client.body.getString("model"));
        assertTrue(client.body.getBooleanValue("quad"));
        client.reply = "{\"code\":0,\"data\":{\"status\":\"success\",\"output\":{"
            + "\"model_url\":\"https://cdn.test/model.FBX?file=.glb\"}}}";
        assertEquals("fbx", model.getResult("task-1").getAssets().get(0).getFormat());
    }

    /**
     * 验证纯 Base64 会先换取令牌，再用令牌创建任务，临时图片在请求完成后清理。
     */
    @Test
    public void uploadsBase64WithoutLeakingTemporaryFile() {
        Image image = new Image();
        image.setB64Json(Base64.getEncoder().encodeToString(new byte[]{-1, -40, -1, -32}));
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        request.setReferenceImage(image);
        assertFalse(model.generate(request).isError());
        assertTrue(client.uploaded.getName().endsWith(".jpg"));
        assertFalse(client.uploaded.exists());
        assertEquals("token-1", client.body.get("input"));
    }

    /**
     * 模拟上传阶段返回余额、配额或令牌异常，确保错误直接传递且不会继续创建任务。
     */
    @Test
    public void stopsAfterUploadFailure() {
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        request.setReferenceImage(Image.ofBytes(new byte[]{-1, -40, -1, -32}, "image/jpeg"));
        client.uploadReply = "{\"code\":2010,\"status\":\"error\",\"message\":\"rate limited\"}";
        ThreeDResponse error = model.generate(request);
        assertEquals("2010", error.getErrorCode());
        assertEquals("rate limited", error.getErrorMessage());
        assertFalse(client.uploaded.exists());
        client.uploadReply = "{\"code\":0,\"data\":{}}";
        assertTrue(model.generate(request).isError());
        assertNull(client.body);
    }

    /**
     * 验证未配置凭据、提示词过长或参数互斥时无需调用服务端。
     */
    @Test
    public void rejectsInvalidSettingsBeforeSubmit() {
        assertTrue(model.generate(new GenerateThreeDRequest()).isError());
        GenerateThreeDRequest request = textRequest();
        request.setPrompt(String.join("", Collections.nCopies(1025, "a")));
        assertTrue(model.generate(request).isError());
        request = textRequest();
        request.setTexture(false);
        request.setPbr(true);
        assertTrue(model.generate(request).isError());
        request.setPbr(false);
        request.addOption("quad", true);
        assertTrue(model.generate(request).isError());
        request = textRequest();
        request.addTargetFormat("STL");
        assertTrue(model.generate(request).isError());
        request = textRequest();
        request.addOption("upscale", "true");
        assertTrue(model.generate(request).isError());
        request = textRequest();
        request.setPolygonCount(0);
        assertTrue(model.generate(request).isError());
        model.getConfig().setApiKey(" ");
        assertTrue(model.generate(textRequest()).isError());
        assertTrue(model.getResult("task-1").isError());
        assertNull(client.url);
    }

    /**
     * 验证非 HTTP 地址、缺少主视图、无有效辅图、视图过多以及非法图片数据都会被拒绝。
     */
    @Test
    public void rejectsInvalidImagesAndViewCounts() {
        Image front = Image.ofUrl("https://img.test/front.png");
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        request.setReferenceImages(Arrays.asList(null, front));
        assertTrue(model.generate(request).isError());
        request.setReferenceImages(Arrays.asList(front, null));
        assertTrue(model.generate(request).isError());
        request.setReferenceImages(Arrays.asList(front, front, front, front, front));
        assertTrue(model.generate(request).isError());
        request.setReferenceImages(null);
        request.setReferenceImage(Image.ofUrl("file:///etc/image.jpg"));
        assertTrue(model.generate(request).isError());
        request.setReferenceImage(Image.ofBytes(new byte[]{1, 2}, "image/png"));
        assertTrue(model.generate(request).isError());
        Image invalid = new Image();
        invalid.setB64Json("%%%");
        request.setReferenceImage(invalid);
        assertTrue(model.generate(request).isError());
        assertNull(client.url);
        assertNull(client.uploaded);
    }

    /**
     * 查询中的请求级 success 不表示任务完成，需以 data.status 和 data.progress 为准。
     */
    @Test
    public void mapsTaskLifecycleAndProgress() {
        client.reply = "{\"code\":0,\"status\":\"success\",\"data\":{\"status\":\"queued\"}}";
        assertEquals(ThreeDTaskStatus.QUEUED, model.getResult("job").getStatus());
        assertEquals("https://openapi.tripo3d.ai/v3/tasks/job", client.url);
        assertEquals("Bearer test-key", client.headers.get("Authorization"));
        client.reply = "{\"code\":0,\"data\":{\"status\":\"running\",\"progress\":63}}";
        ThreeDResponse running = model.getResult("job");
        assertEquals(ThreeDTaskStatus.RUNNING, running.getStatus());
        assertEquals("job", running.getTaskId());
        assertEquals(Integer.valueOf(63), running.getProgress());
        assertNotNull(running.getMetadata("provider.response"));
        client.reply = "{\"code\":0,\"data\":{\"status\":\"cancelled\"}}";
        assertEquals(ThreeDTaskStatus.CANCELED, model.getResult("job").getStatus());
        client.reply = "{\"code\":0,\"data\":{\"status\":\"new_state\"}}";
        assertEquals(ThreeDTaskStatus.UNKNOWN, model.getResult("job").getStatus());
    }

    /**
     * 验证任务失败、审核拒绝、链接过期和缺少有效模型时都不会报告成功。
     */
    @Test
    public void mapsFailedTasksAndExpiredOutputs() {
        client.reply = "{\"code\":0,\"data\":{\"status\":\"failed\","
            + "\"error_code\":2020,\"error_message\":\"invalid input\"}}";
        ThreeDResponse failed = model.getResult("job");
        assertTrue(failed.isError());
        assertEquals("2020", failed.getErrorCode());
        assertEquals("invalid input", failed.getErrorMessage());
        for (String data : Arrays.asList("{\"status\":\"banned\"}", "{\"status\":\"expired\"}",
            "{\"status\":\"success\",\"files_expired\":true}", "{\"status\":\"success\"}",
            "{\"status\":\"success\",\"output\":{\"model_url\":\"file:///test.glb\"}}")) {
            client.reply = "{\"code\":0,\"data\":" + data + "}";
            ThreeDResponse result = model.getResult("job");
            assertEquals(ThreeDTaskStatus.FAILED, result.getStatus());
            assertTrue(result.isError());
            assertTrue(result.getAssets().isEmpty());
            assertEquals("job", result.getTaskId());
        }
    }

    /**
     * 验证异常回执、不同任务编号和含路径控制字符的编号不会导致错误轮询。
     */
    @Test
    public void rejectsMalformedResponsesAndInvalidIds() {
        assertTrue(model.getResult("../test").isError());
        assertTrue(model.getResult("").isError());
        assertNull(client.url);
        for (String raw : new String[]{null, "null", "", "[]", "{}", "<html>", "{\"code\":0,\"data\":[]}",
            "{\"code\":0,\"data\":{\"status\":\"queued\"}}"}) {
            client.reply = raw;
            assertTrue(model.generate(textRequest()).isError());
        }
        client.reply = "{\"code\":0,\"data\":{\"task_id\":\"wrong\",\"status\":\"running\"}}";
        assertTrue(model.getResult("job").isError());
    }

    /**
     * 模拟 Tripo 的三类 HTTP 请求，分别记录任务表单和上传文件。
     */
    private static class RecordingClient extends AgentsFlexHttpClient {
        /**
         * 下一次任务提交或查询使用的模拟响应。
         */
        String reply = "{\"code\":0,\"data\":{\"task_id\":\"task-1\"}}";

        /**
         * 文件上传接口默认返回一个测试用令牌。
         */
        String uploadReply = "{\"code\":0,\"data\":{\"file_token\":\"token-1\"}}";

        /**
         * 最近一次任务提交或查询的完整地址。
         */
        String url;

        /**
         * 记录最后一次任务请求中的鉴权和内容类型。
         */
        Map<String, String> headers;

        /**
         * 提交生成任务的 JSON 载荷。
         */
        JSONObject body;

        /**
         * 上传时的临时文件引用，用于校验生命周期。
         */
        File uploaded;

        /**
         * 校验上传端点和临时文件存在性，返回预设令牌或错误。
         */
        @Override
        public String multipartString(String url, Map<String, String> headers, Map<String, Object> payload) {
            assertEquals("https://openapi.tripo3d.ai/v3/files", url);
            assertEquals("Bearer test-key", headers.get("Authorization"));
            uploaded = (File) payload.get("file");
            assertTrue(uploaded.isFile());
            return uploadReply;
        }

        /**
         * 捕获提交请求的路由、请求头和 JSON 参数。
         */
        @Override
        public String post(String url, Map<String, String> headers, String payload) {
            this.url = url;
            this.headers = headers;
            this.body = JSON.parseObject(payload);
            return reply;
        }

        /**
         * 模拟读取指定任务并记录该次查询的鉴权信息。
         */
        @Override
        public String get(String url, Map<String, String> headers) {
            this.url = url;
            this.headers = headers;
            return reply;
        }
    }
}
