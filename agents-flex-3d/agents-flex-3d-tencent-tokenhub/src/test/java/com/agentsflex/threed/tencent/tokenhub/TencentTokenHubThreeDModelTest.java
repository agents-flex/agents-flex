package com.agentsflex.threed.tencent.tokenhub;

import com.agentsflex.core.model.client.AgentsFlexHttpClient;
import com.agentsflex.core.model.image.Image;
import com.agentsflex.core.model.threed.GenerateThreeDRequest;
import com.agentsflex.core.model.threed.ThreeDResponse;
import com.agentsflex.core.model.threed.ThreeDTaskStatus;
import okhttp3.OkHttpClient;
import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * TencentTokenHubThreeDModelTest，覆盖对应 3D 功能的自动化验证场景。
 */
public class TencentTokenHubThreeDModelTest {
    /**
     * 提交文本生成任务并查询异步任务状态。
     */
    @Test
    public void submitsTextTaskAndQueriesStatus() {
        RecordingClient client = new RecordingClient();
        client.postResponse = "{\"id\":\"task-1\",\"status\":\"queued\"}";
        TencentTokenHubThreeDModel model = new TencentTokenHubThreeDModel(config(), client);
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        request.setPrompt("a simple ceramic cup");
        request.setTexture(false);
        request.setPbr(true);
        request.addTargetFormat("GLB");
        ThreeDResponse submitted = model.generate(request);
        assertEquals("task-1", submitted.getTaskId());
        assertEquals(ThreeDTaskStatus.QUEUED, submitted.getStatus());
        assertEquals("https://tokenhub.tencentmaas.com/v1/api/3d/submit", client.url);
        assertEquals("Bearer test-token", client.headers.get("Authorization"));
        assertTrue(client.payload.contains("\"generate_type\":\"Geometry\""));
        assertTrue(client.payload.contains("\"enable_pbr\":true"));

        client.postResponse =
            "{\"id\":\"task-1\",\"status\":\"completed\",\"data\":[{\"type\":\"GLB\",\"url\":\"https://asset.test/model.zip\"}]}";
        ThreeDResponse result = model.getResult("task-1");
        assertEquals(ThreeDTaskStatus.SUCCEEDED, result.getStatus());
        assertEquals(1, result.getAssets().size());
        assertEquals("application/zip", result.getAssets().get(0).getMimeType());
        assertTrue(client.url.endsWith("/v1/api/3d/query"));
        assertTrue(client.payload.contains("\"id\":\"task-1\""));
    }

    /**
     * 验证单图请求参数映射以及缺少视角标签的多视图请求被拒绝。
     */
    @Test
    public void submitsImageTaskAndRejectsUnlabeledMultiView() {
        RecordingClient client = new RecordingClient();
        client.postResponse = "{\"id\":\"img-task\",\"status\":\"queued\"}";
        TencentTokenHubThreeDModel model = new TencentTokenHubThreeDModel(config(), client);
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        request.setReferenceImage(Image.ofUrl("https://example.test/cup.png"));
        assertEquals("img-task", model.generate(request).getTaskId());
        assertTrue(client.payload.contains("\"image_url\":\"https://example.test/cup.png\""));
        request.addReferenceImage(Image.ofUrl("https://example.test/cup-side.png"));
        assertTrue(model.generate(request).getErrorMessage().contains("viewTypes"));

        request.addOption("viewTypes", java.util.Arrays.asList("front", "left"));
        assertEquals("img-task", model.generate(request).getTaskId());
        assertTrue(client.payload.contains("\"image_url\":\"https://example.test/cup.png\""));
        assertTrue(
            client.payload.contains(
                "\"multi_view_images\":[{\"view_type\":\"left\",\"view_image_url\":\"https://example.test/cup-side.png\"}]"));
    }

    /**
     * 验证 TokenHub 错误响应被转换为统一错误信息。
     */
    @Test
    public void mapsProviderErrors() {
        RecordingClient client = new RecordingClient();
        client.postResponse = "{\"code\":40001,\"message\":\"invalid request\"}";
        ThreeDResponse response = new TencentTokenHubThreeDModel(config(), client).getResult("task-2");
        assertTrue(response.isError());
        assertEquals("40001", response.getErrorCode());
        assertEquals("invalid request", response.getErrorMessage());
    }

    /**
     * 创建带有测试凭据的服务商配置对象。
     */
    private TencentTokenHubThreeDModelConfig config() {
        TencentTokenHubThreeDModelConfig config = new TencentTokenHubThreeDModelConfig();
        config.setApiKey("test-token");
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
         * 最近一次请求访问的完整 URL。
         */
        String url;

        /**
         * 最近一次 POST 请求发送的 JSON 请求体。
         */
        String payload;

        /**
         * 最近一次请求使用的 HTTP 请求头。
         */
        Map<String, String> headers;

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
    }
}
