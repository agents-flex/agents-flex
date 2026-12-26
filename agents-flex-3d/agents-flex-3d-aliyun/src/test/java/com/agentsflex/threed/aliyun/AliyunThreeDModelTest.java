package com.agentsflex.threed.aliyun;

import com.agentsflex.core.model.client.AgentsFlexHttpClient;
import com.agentsflex.core.model.image.Image;
import com.agentsflex.core.model.threed.GenerateThreeDRequest;
import com.agentsflex.core.model.threed.ThreeDTaskStatus;
import okhttp3.OkHttpClient;
import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * AliyunThreeDModelTest，覆盖对应 3D 功能的自动化验证场景。
 */
public class AliyunThreeDModelTest {
    /**
     * 提交文本生成任务，并验证异步请求头、服务端点和任务编号解析。
     */
    @Test
    public void submitsTextTaskWithAsyncHeaderAndParsesTaskId() {
        RecordingClient client = new RecordingClient();
        client.postResponse =
            "{\"output\":{\"task_id\":\"task-123\",\"task_status\":\"PENDING\"},\"request_id\":\"req-1\"}";
        AliyunThreeDModel model = new AliyunThreeDModel(config(), client);
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        request.setPrompt("A low-poly red car");
        assertEquals(ThreeDTaskStatus.QUEUED, model.generate(request).getStatus());
        assertTrue(
            client.url.startsWith(
                "https://workspace-1.cn-beijing.maas.aliyuncs.com/api/v1/services/aigc/video-generation/3d-generation"));
        assertEquals("enable", client.headers.get("X-DashScope-Async"));
        assertTrue(client.payload.contains("A low-poly red car"));
    }

    /**
     * 解析成功响应中的 GLB 下载地址、任务状态和预览图信息。
     */
    @Test
    public void parsesSuccessAssetAndPreview() {
        RecordingClient client = new RecordingClient();
        client.getResponse =
            "{\"output\":{\"task_id\":\"task-123\",\"task_status\":\"SUCCEEDED\",\"results\":[{\"pbr_model_url\":\"https://asset.test/model.glb\",\"rendered_image_url\":\"https://asset.test/preview.png\"}]}}";
        AliyunThreeDModel model = new AliyunThreeDModel(config(), client);
        assertEquals(1, model.getResult("task-123").getAssets().size());
        assertEquals(
            "https://asset.test/model.glb", model.getResult("task-123").getAssets().get(0).getUrl());
        assertEquals(ThreeDTaskStatus.SUCCEEDED, model.getResult("task-123").getStatus());
    }

    /**
     * 验证不可公开访问的图片和不受支持的输出格式会被拒绝。
     */
    @Test
    public void validatesImageUrlAndUnsupportedFormats() {
        AliyunThreeDModel model = new AliyunThreeDModel(config(), new RecordingClient());
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        request.setReferenceImage(Image.ofBytes(new byte[]{1}, "image/png"));
        assertTrue(model.generate(request).getErrorMessage().contains("publicly accessible"));
        request.setReferenceImage(null);
        request.setPrompt("A chair");
        request.addTargetFormat("OBJ");
        assertTrue(model.generate(request).getErrorMessage().contains("GLB and FBX"));
    }

    /**
     * 验证缺少百炼业务空间 ID 时返回配置错误。
     */
    @Test
    public void requiresApiKeyAndWorkspace() {
        AliyunThreeDModelConfig config = new AliyunThreeDModelConfig();
        config.setApiKey("key");
        assertTrue(
            new AliyunThreeDModel(config, new RecordingClient())
                .generate(new GenerateThreeDRequest())
                .getErrorMessage()
                .contains("workspaceId"));
    }

    /**
     * 创建带有测试凭据的服务商配置对象。
     */
    private AliyunThreeDModelConfig config() {
        AliyunThreeDModelConfig config = new AliyunThreeDModelConfig();
        config.setWorkspaceId("workspace-1");
        config.setApiKey("test-key");
        return config;
    }

    /**
     * 记录模型适配器发出的 HTTP 请求，以便断言 URL、请求头和请求体。
     */
    private static class RecordingClient extends AgentsFlexHttpClient {
        /**
         * 模拟 POST 请求的预设响应内容。
         */
        String postResponse;

        /**
         * 模拟 GET 请求的预设响应内容。
         */
        String getResponse;

        /**
         * 最近一次请求访问的完整 URL。
         */
        String url;

        /**
         * 最近一次请求使用的 HTTP 请求头。
         */
        Map<String, String> headers;

        /**
         * 最近一次 POST 请求发送的 JSON 请求体。
         */
        String payload;

        /**
         * 创建底层客户端并初始化请求记录器。
         */
        RecordingClient() {
            super(new OkHttpClient());
        }

        /**
         * 捕获适配器发出的网络请求参数并返回预设响应。
         */
        @Override
        public String post(String url, Map<String, String> headers, String payload) {
            this.url = url;
            this.headers = headers;
            this.payload = payload;
            return postResponse;
        }

        /**
         * 捕获适配器发出的网络请求参数并返回预设响应。
         */
        @Override
        public String get(String url, Map<String, String> headers) {
            this.url = url;
            this.headers = headers;
            return getResponse;
        }
    }
}
