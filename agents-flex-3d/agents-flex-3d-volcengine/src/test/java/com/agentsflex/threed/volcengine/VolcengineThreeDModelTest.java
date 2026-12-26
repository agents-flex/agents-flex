package com.agentsflex.threed.volcengine;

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
 * VolcengineThreeDModelTest，覆盖对应 3D 功能的自动化验证场景。
 */
public class VolcengineThreeDModelTest {
    /**
     * 提交图生 3D 请求并验证目标格式和细分命令编码。
     */
    @Test
    public void submitsImageTaskWithFormatAndSubdivisionCommands() {
        RecordingClient client = new RecordingClient();
        client.postResponse =
            "{\"id\":\"task-1\",\"model\":\"doubao-seed3d-2-0-260328\",\"status\":\"queued\"}";
        VolcengineThreeDModel model = new VolcengineThreeDModel(config(), client);
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        request.setReferenceImage(Image.ofUrl("https://example.test/boat.png"));
        request.addTargetFormat("GLB");
        request.addOption("subdivisionlevel", "medium");
        assertEquals(ThreeDTaskStatus.QUEUED, model.generate(request).getStatus());
        assertEquals("https://ark.cn-beijing.volces.com/api/v3/contents/generations/tasks", client.url);
        assertEquals("Bearer test-key", client.headers.get("Authorization"));
        assertTrue(client.payload.contains("--subdivisionlevel medium --fileformat glb"));
        assertTrue(client.payload.contains("https://example.test/boat.png"));
    }

    /**
     * 解析压缩包资产并保留服务商报告的原始模型格式。
     */
    @Test
    public void parsesZipAssetAndProviderFormat() {
        RecordingClient client = new RecordingClient();
        client.getResponse =
            "{\"id\":\"task-1\",\"status\":\"succeeded\",\"fileformat\":\"obj\",\"content\":{\"file_url\":\"https://asset.test/model.zip\"}}";
        VolcengineThreeDModel model = new VolcengineThreeDModel(config(), client);
        com.agentsflex.core.model.threed.ThreeDResponse response = model.getResult("task-1");
        assertEquals(ThreeDTaskStatus.SUCCEEDED, response.getStatus());
        assertEquals("zip", response.getAssets().get(0).getFormat());
        assertEquals("application/zip", response.getAssets().get(0).getMimeType());
        assertEquals("obj", response.getMetadata("provider.fileFormat"));
        assertTrue(client.url.endsWith("/tasks/task-1"));
    }

    /**
     * 验证不支持的生成模式、多个输入图片和扩展选项会被拒绝。
     */
    @Test
    public void rejectsTextMultiViewAndUnsupportedOptions() {
        VolcengineThreeDModel model = new VolcengineThreeDModel(config(), new RecordingClient());
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        assertTrue(model.generate(request).getErrorMessage().contains("requires an input image"));
        request.setReferenceImage(Image.ofUrl("https://example.test/a.png"));
        request.addReferenceImage(Image.ofUrl("https://example.test/b.png"));
        assertTrue(model.generate(request).getErrorMessage().contains("exactly one"));
        request.setReferenceImage(null);
        request.setReferenceImages(
            java.util.Collections.singletonList(Image.ofUrl("https://example.test/a.png")));
        request.addOption("unrecognized", true);
        assertTrue(
            model.generate(request).getErrorMessage().contains("Unsupported Volcengine Seed3D option"));
    }

    /**
     * 创建带有测试凭据的服务商配置对象。
     */
    private VolcengineThreeDModelConfig config() {
        VolcengineThreeDModelConfig config = new VolcengineThreeDModelConfig();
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
