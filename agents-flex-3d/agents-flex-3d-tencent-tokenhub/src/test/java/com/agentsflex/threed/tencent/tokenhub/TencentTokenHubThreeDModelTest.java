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
import static org.junit.Assert.assertFalse;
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
        assertFalse(client.payload.contains("viewTypes"));

        // 全部图像放入列表时，第一张仍为正面，第二张应与第二个视角配对。
        request.setReferenceImage(null);
        request.setReferenceImages(java.util.Arrays.asList(
            Image.ofUrl("https://example.test/front.png"), Image.ofUrl("https://example.test/side.png")));
        assertFalse(model.generate(request).isError());
        assertTrue(client.payload.contains("\"image_url\":\"https://example.test/front.png\""));
        assertTrue(client.payload.contains("\"view_image_url\":\"https://example.test/side.png\""));
    }

    /**
     * 按真实响应模拟连续两次不回显任务编号的查询，确保整个等待期间始终使用提交编号。
     */
    @Test
    public void pollsUntilCompletedWithoutEchoedTaskId() {
        RecordingClient client = new RecordingClient() {
            /** 记录已经调用的查询次数，首次返回运行中，第二次返回资产。 */
            private int queries;

            /** 区分提交和查询接口，验证查询请求始终携带原任务编号。 */
            @Override
            public String post(String url, Map<String, String> headers, String payload) {
                if (url.endsWith("/submit")) return "{\"id\":\"job-1\"}";
                assertTrue(payload.contains("\"id\":\"job-1\""));
                if (++queries == 1) return "{\"request_id\":\"r1\",\"status\":\"in_progress\"}";
                return "{\"request_id\":\"r2\",\"status\":\"completed\",\"data\":["
                    + "{\"type\":\"glb\",\"url\":\"https://asset.test/model.glb\","
                    + "\"preview_image_url\":\"https://asset.test/model.png\"}]}";
            }
        };
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        request.setPrompt("blue mug");
        ThreeDResponse result = new TencentTokenHubThreeDModel(config(), client)
            .generateAndWait(request, 2000, 1);
        assertEquals(ThreeDTaskStatus.SUCCEEDED, result.getStatus());
        assertEquals("job-1", result.getTaskId());
        assertEquals("https://asset.test/model.png", result.getAssets().get(0).getThumbnailUrl());
    }

    /**
     * 验证嵌套结果、错误对象和缺失必要字段的响应不会触发类型转换异常或空结果成功。
     */
    @Test
    public void handlesNestedResultsAndMalformedResponses() {
        RecordingClient client = new RecordingClient();
        TencentTokenHubThreeDModel model = new TencentTokenHubThreeDModel(config(), client);
        client.postResponse = "{\"data\":{\"status\":\"success\",\"result_files\":["
            + "{\"type\":\"stl\",\"url\":\"https://asset.test/model.stl\"}]}}";
        assertEquals("model/stl", model.getResult("job").getAssets().get(0).getMimeType());
        client.postResponse = "{\"error\":{\"code\":\"Denied\",\"message\":\"invalid key\"}}";
        ThreeDResponse failed = model.getResult("job");
        assertEquals("Denied", failed.getErrorCode());
        assertEquals(ThreeDTaskStatus.FAILED, failed.getStatus());
        assertEquals("job", failed.getTaskId());
        client.postResponse = "{\"code\":\"InvalidArgument\"}";
        assertTrue(model.getResult("job").isError());
        client.postResponse = "{\"status\":\"completed\",\"data\":[]}";
        assertTrue(model.getResult("job").isError());
        client.postResponse = "{\"status\":\"queued\"}";
        assertTrue(model.generate(new GenerateThreeDRequest()).isError());
        client.postResponse = "<html>";
        assertTrue(model.getResult("job").isError());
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
