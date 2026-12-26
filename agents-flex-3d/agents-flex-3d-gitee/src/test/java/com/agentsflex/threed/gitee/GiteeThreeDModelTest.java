package com.agentsflex.threed.gitee;

import com.agentsflex.core.model.client.AgentsFlexHttpClient;
import com.agentsflex.core.model.image.Image;
import com.agentsflex.core.model.threed.GenerateThreeDRequest;
import com.agentsflex.core.model.threed.ThreeDGenerationMode;
import com.agentsflex.core.model.threed.ThreeDResponse;
import com.agentsflex.core.model.threed.ThreeDTaskStatus;
import okhttp3.OkHttpClient;
import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.*;

/**
 * 验证 Gitee 图生 3D 请求编码、任务查询、输入限制及错误解析。
 */
public class GiteeThreeDModelTest {
    /**
     * 验证 URL 图片会先下载，再以 multipart 二进制字段提交并解析任务编号。
     */
    @Test
    public void submitsImageAsMultipartAndParsesTaskId() {
        RecordingClient client = new RecordingClient();
        client.multipartResponse = "{\"task_id\":\"gitee-task-1\",\"status\":\"pending\"}";
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        request.setReferenceImage(Image.ofUrl("https://example.test/boat.png"));
        request.setTexture(false);
        request.setSeed(1234);
        request.addTargetFormat("GLB");
        request.addOption("num_inference_steps", 5);
        request.addOption("octree_resolution", 128);
        request.addOption("guidance_scale", 5);
        ThreeDResponse response = new GiteeThreeDModel(config(), client).generate(request);
        assertFalse(response.isError());
        assertEquals("gitee-task-1", response.getTaskId());
        assertEquals(ThreeDTaskStatus.QUEUED, response.getStatus());
        assertEquals("https://api.moark.com/v1/async/image-to-3d", client.url);
        assertEquals("Bearer test-key", client.headers.get("Authorization"));
        assertEquals("Hunyuan3D-2", client.payload.get("model"));
        assertEquals("glb", client.payload.get("type"));
        assertEquals(Boolean.FALSE, client.payload.get("texture"));
        assertEquals(1234, client.payload.get("seed"));
        assertEquals(5, client.payload.get("num_inference_steps"));
        assertArrayEquals(new byte[]{1, 2, 3}, (byte[]) client.payload.get("image"));
    }

    /**
     * 验证仅含内存字节或 Base64 的参考图片同样可用于图生 3D。
     */
    @Test
    public void acceptsImageBytesAndBase64() {
        RecordingClient client = new RecordingClient();
        client.multipartResponse = "{\"task_id\":\"task-2\",\"status\":\"queued\"}";
        GiteeThreeDModel model = new GiteeThreeDModel(config(), client);
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        request.setReferenceImage(Image.ofBytes(new byte[]{4, 5}, "image/png"));
        assertFalse(model.generate(request).isError());
        assertArrayEquals(new byte[]{4, 5}, (byte[]) client.payload.get("image"));
        Image image = new Image();
        image.setB64Json("Bgc=");
        request.setReferenceImage(image);
        assertFalse(model.generate(request).isError());
        assertArrayEquals(new byte[]{6, 7}, (byte[]) client.payload.get("image"));
    }

    /**
     * 验证成功响应中的模型 URL 会被映射为 GLB 资产，并保留原始响应元数据。
     */
    @Test
    public void parsesSuccessAssetAndMetadata() {
        RecordingClient client = new RecordingClient();
        client.getResponse = "{\"task_id\":\"task-3\",\"status\":\"success\",\"output\":{"
            + "\"file_url\":\"https://asset.test/model.glb?sign=test\"},\"started_at\":1,\"completed_at\":2}";
        ThreeDResponse response = new GiteeThreeDModel(config(), client).getResult("task-3");
        assertFalse(response.isError());
        assertEquals(ThreeDTaskStatus.SUCCEEDED, response.getStatus());
        assertEquals(1, response.getAssets().size());
        assertEquals("glb", response.getAssets().get(0).getFormat());
        assertEquals("model/gltf-binary", response.getAssets().get(0).getMimeType());
        assertEquals("https://api.moark.com/v1/task/task-3", client.url);
        assertNotNull(response.getMetadata("provider.response"));
    }

    /**
     * 验证文生、多图、不受支持的格式和服务端错误都会返回明确的错误信息。
     */
    @Test
    public void validatesInputsAndMapsErrors() {
        RecordingClient client = new RecordingClient();
        GiteeThreeDModel model = new GiteeThreeDModel(config(), client);
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        request.setPrompt("boat");
        assertTrue(model.generate(request).getErrorMessage().contains("image-to-3D only"));
        request.setPrompt(null);
        request.setReferenceImage(Image.ofUrl("https://example.test/a.png"));
        request.addReferenceImage(Image.ofUrl("https://example.test/b.png"));
        assertTrue(model.generate(request).isError());
        request.setReferenceImages(null);
        request.addTargetFormat("FBX");
        assertTrue(model.generate(request).getErrorMessage().contains("GLB"));
        client.getResponse = "{\"error\":\"invalid_request\",\"message\":\"bad image\"}";
        ThreeDResponse error = model.getResult("task-4");
        assertTrue(error.isError());
        assertEquals("bad image", error.getErrorMessage());
    }

    /**
     * 验证 Hi3DGen 从请求覆盖默认模型，并按平台要求单独提交实际文件格式。
     */
    @Test
    public void mapsHi3DGenFormatsAndProtectsReservedFields() {
        RecordingClient client = new RecordingClient();
        client.multipartResponse = "{\"task_id\":\"task-hi\"}";
        GiteeThreeDModel model = new GiteeThreeDModel(config(), client);
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        request.addReferenceImage(Image.ofBytes(new byte[]{1}, "image/png"));
        request.setModel(GiteeThreeDModels.HI_3D_GEN);
        request.addOption("model", "wrong-model");
        request.addOption("image", "wrong-image");
        request.addOption("file_format", "wrong-format");
        request.addOption("type", "wrong-type");
        request.addOption("steps", 10);
        assertEquals(ThreeDTaskStatus.SUBMITTED, model.generate(request).getStatus());
        assertEquals("glb", client.payload.get("file_format"));
        request.addTargetFormat("STL");
        assertFalse(model.generate(request).isError());
        assertEquals("Hi3DGen", client.payload.get("model"));
        assertEquals("glb", client.payload.get("type"));
        assertEquals("stl", client.payload.get("file_format"));
        assertArrayEquals(new byte[]{1}, (byte[]) client.payload.get("image"));
        assertFalse(client.payload.containsKey("steps"));
        assertFalse(client.payload.containsKey("texture"));
        client.getResponse = "{\"status\":\"success\",\"output\":{"
            + "\"file_url\":\"https://files.test/mesh.STL?source=.glb#view\"}}";
        ThreeDResponse result = model.getResult("task-hi");
        assertEquals("task-hi", result.getTaskId());
        assertEquals("stl", result.getAssets().get(0).getFormat());
        assertEquals("model/stl", result.getAssets().get(0).getMimeType());
    }

    /**
     * 验证 Idol 仅传递高斯重建参数，且不会把混元模型的纹理字段发给其他模型。
     */
    @Test
    public void mapsIdolParameters() {
        RecordingClient client = new RecordingClient();
        client.multipartResponse = "{\"task_id\":\"task-idol\",\"status\":\"waiting\"}";
        GiteeThreeDModelConfig config = config();
        config.setModel(GiteeThreeDModels.IDOL);
        GiteeThreeDModel model = new GiteeThreeDModel(config, client);
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        request.setReferenceImage(Image.ofBytes(new byte[]{1}, "image/png"));
        request.setSeed(42);
        request.addOption("mode", "synthetic");
        request.addOption("steps", 50);
        request.addOption("crop_margin", -1);
        request.addOption("num_gaussians", 262144);
        request.addOption("cfg_strength", 3.5);
        request.addOption("rescale_t", 3);
        assertEquals(ThreeDTaskStatus.QUEUED, model.generate(request).getStatus());
        assertEquals("Idol", client.payload.get("model"));
        assertEquals(42, client.payload.get("seed"));
        for (String option : request.getOptions().keySet()) {
            assertEquals(request.getOption(option), client.payload.get(option));
        }
        assertFalse(client.payload.containsKey("texture"));
        assertFalse(client.payload.containsKey("file_format"));
        client.getResponse = "{\"status\":\"success\",\"output\":{\"file_url\":\"https://files.test/gs.ply\"}}";
        assertEquals("ply", model.getResult("task-idol").getAssets().get(0).getFormat());
    }

    /**
     * 复现排队和运行时的空时间戳，确认框架可以连续轮询直至成功。
     */
    @Test
    public void waitsThroughNullableTimestamps() {
        RecordingClient client = new RecordingClient() {
            /**
             * 用于依次返回运行中和成功响应的查询计数器。
             */
            private int count;

            /**
             * 模拟查询响应省略任务号且尚未生成文件的场景。
             */
            @Override
            public String get(String url, Map<String, String> headers) {
                assertEquals("https://api.moark.com/v1/task/job", url);
                assertEquals("Bearer test-key", headers.get("Authorization"));
                if (++count == 1) {
                    return "{\"status\":\"in_progress\",\"started_at\":1,\"completed_at\":null,\"output\":null}";
                }
                return "{\"status\":\"success\",\"output\":{\"file_url\":\"https://files.test/mesh.glb\"}}";
            }
        };
        client.multipartResponse = "{\"task_id\":\"job\",\"status\":\"waiting\","
            + "\"started_at\":null,\"completed_at\":null,\"output\":null}";
        GiteeThreeDModel model = new GiteeThreeDModel(config(), client);
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        request.setReferenceImage(Image.ofBytes(new byte[]{1}, "image/png"));
        ThreeDResponse result = model.generateAndWait(request, 2000, 1);
        assertEquals(ThreeDTaskStatus.SUCCEEDED, result.getStatus());
        assertEquals("job", result.getTaskId());
        assertEquals(1, result.getAssets().size());
    }

    /**
     * 验证错误和取消均结束轮询，空数据、非法下载地址不会被误判成有效模型。
     */
    @Test
    public void handlesProviderErrorsAndIncompleteResults() {
        RecordingClient client = new RecordingClient();
        GiteeThreeDModel model = new GiteeThreeDModel(config(), client);
        client.getResponse = "{\"status\":\"in_progress\",\"started_at\":1,\"completed_at\":null}";
        ThreeDResponse running = model.getResult("job");
        assertEquals(ThreeDTaskStatus.RUNNING, running.getStatus());
        assertEquals(1, running.getMetadata("provider.startedAt"));
        assertNull(running.getMetadata("provider.completedAt"));
        client.getResponse = "{\"status\":\"cancelled\"}";
        assertEquals(ThreeDTaskStatus.CANCELED, model.getResult("job").getStatus());
        client.getResponse = "{\"status\":\"failed\",\"error_code\":\"invalid_image\",\"message\":\"bad image\"}";
        assertEquals("invalid_image", model.getResult("job").getErrorCode());
        client.getResponse = "{\"error\":{\"code\":\"denied\",\"message\":\"no permission\"}}";
        assertEquals("denied", model.getResult("job").getErrorCode());
        client.getResponse = "{\"error\":404,\"message\":\"任务不存在\"}";
        ThreeDResponse missing = model.getResult("job");
        assertTrue(missing.isError());
        assertEquals("404", missing.getErrorCode());
        assertEquals("任务不存在", missing.getErrorMessage());
        for (String raw : new String[]{null, "", "<html>", "null", "{}", "{\"status\":\"success\"}",
            "{\"status\":\"success\",\"output\":{\"file_url\":\"file:///tmp/bad.glb\"}}"}) {
            client.getResponse = raw;
            ThreeDResponse response = model.getResult("job");
            assertTrue(response.isError());
            assertEquals("job", response.getTaskId());
        }
        client.getResponse = "{\"status\":\"success\",\"output\":{\"file_url\":\"https://host.test/file?x=.glb\"}}";
        assertNull(model.getResult("job").getAssets().get(0).getFormat());
    }

    /**
     * 确认不合法的任务编号、模型和图片均在发起网络请求前被拒绝。
     */
    @Test
    public void rejectsInvalidRequestsBeforeUpload() {
        RecordingClient client = new RecordingClient();
        GiteeThreeDModel model = new GiteeThreeDModel(config(), client);
        assertTrue(model.getResult("../job").isError());
        assertTrue(model.getResult(" ").isError());
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        Image image = new Image();
        image.setB64Json("%%%");
        request.setReferenceImage(image);
        assertTrue(model.generate(request).isError());
        request.setReferenceImage(Image.ofBytes(new byte[]{1}, "image/png"));
        request.setPrompt("ignored prompt");
        assertTrue(model.generate(request).isError());
        request.setPrompt(null);
        request.setModel(GiteeThreeDModels.IDOL);
        request.setTexture(true);
        assertTrue(model.generate(request).isError());
        request.setTexture(null);
        request.setModel("unknown");
        assertTrue(model.generate(request).isError());
        request.setModel(GiteeThreeDModels.HI_3D_GEN);
        request.addTargetFormat("OBJ");
        assertTrue(model.generate(request).isError());
        request.addTargetFormat("GLB");
        assertTrue(model.generate(request).isError());
        assertNull(client.url);
        request.setTargetFormats(null);
        client.multipartResponse = "{\"status\":\"waiting\"}";
        assertTrue(model.generate(request).isError());
    }

    /**
     * 创建具有测试密钥的配置对象。
     */
    private GiteeThreeDModelConfig config() {
        GiteeThreeDModelConfig config = new GiteeThreeDModelConfig();
        config.setApiKey("test-key");
        return config;
    }

    /**
     * 记录 multipart 和查询请求，避免单元测试依赖外部网络。
     */
    private static class RecordingClient extends AgentsFlexHttpClient {
        /**
         * 最近一次请求的 URL。
         */
        String url;
        /**
         * 最近一次请求的请求头。
         */
        Map<String, String> headers;
        /**
         * 最近一次 multipart 请求体。
         */
        Map<String, Object> payload;
        /**
         * 模拟任务提交响应。
         */
        String multipartResponse;
        /**
         * 模拟任务查询响应。
         */
        String getResponse;

        /**
         * 创建测试用网络请求记录器。
         */
        RecordingClient() {
            super(new OkHttpClient());
        }

        /**
         * 返回预设的远程输入图片字节。
         */
        @Override
        public byte[] getBytes(String url) {
            return new byte[]{1, 2, 3};
        }

        /**
         * 捕获表单请求并返回预设提交响应。
         */
        @Override
        public String multipartString(String url, Map<String, String> headers, Map<String, Object> payload) {
            this.url = url;
            this.headers = headers;
            this.payload = payload;
            return multipartResponse;
        }

        /**
         * 捕获查询请求并返回预设任务状态。
         */
        @Override
        public String get(String url, Map<String, String> headers) {
            this.url = url;
            this.headers = headers;
            return getResponse;
        }
    }
}
