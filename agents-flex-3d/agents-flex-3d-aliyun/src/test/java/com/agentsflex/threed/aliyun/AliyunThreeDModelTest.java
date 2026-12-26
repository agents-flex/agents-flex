package com.agentsflex.threed.aliyun;

import com.agentsflex.core.model.client.AgentsFlexHttpClient;
import com.agentsflex.core.model.image.Image;
import com.agentsflex.core.model.threed.GenerateThreeDRequest;
import com.agentsflex.core.model.threed.ThreeDGenerationMode;
import com.agentsflex.core.model.threed.ThreeDTaskStatus;
import okhttp3.OkHttpClient;
import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.*;

public class AliyunThreeDModelTest {
    @Test
    public void submitsTextTaskWithAsyncHeaderAndParsesTaskId() {
        RecordingClient client = new RecordingClient();
        client.postResponse = "{\"output\":{\"task_id\":\"task-123\",\"task_status\":\"PENDING\"},\"request_id\":\"req-1\"}";
        AliyunThreeDModel model = new AliyunThreeDModel(config(), client);
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        request.setPrompt("A low-poly red car");
        assertEquals(ThreeDTaskStatus.QUEUED, model.generate(request).getStatus());
        assertTrue(client.url.startsWith("https://workspace-1.cn-beijing.maas.aliyuncs.com/api/v1/services/aigc/video-generation/3d-generation"));
        assertEquals("enable", client.headers.get("X-DashScope-Async"));
        assertTrue(client.payload.contains("A low-poly red car"));
    }

    @Test
    public void parsesSuccessAssetAndPreview() {
        RecordingClient client = new RecordingClient();
        client.getResponse = "{\"output\":{\"task_id\":\"task-123\",\"task_status\":\"SUCCEEDED\",\"results\":[{\"pbr_model_url\":\"https://asset.test/model.glb\",\"rendered_image_url\":\"https://asset.test/preview.png\"}]}}";
        AliyunThreeDModel model = new AliyunThreeDModel(config(), client);
        assertEquals(1, model.getResult("task-123").getAssets().size());
        assertEquals("https://asset.test/model.glb", model.getResult("task-123").getAssets().get(0).getUrl());
        assertEquals(ThreeDTaskStatus.SUCCEEDED, model.getResult("task-123").getStatus());
    }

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

    @Test
    public void requiresApiKeyAndWorkspace() {
        AliyunThreeDModelConfig config = new AliyunThreeDModelConfig();
        config.setApiKey("key");
        assertTrue(new AliyunThreeDModel(config, new RecordingClient()).generate(new GenerateThreeDRequest()).getErrorMessage().contains("workspaceId"));
    }

    private AliyunThreeDModelConfig config() {
        AliyunThreeDModelConfig config = new AliyunThreeDModelConfig();
        config.setWorkspaceId("workspace-1");
        config.setApiKey("test-key");
        return config;
    }

    private static class RecordingClient extends AgentsFlexHttpClient {
        String postResponse;
        String getResponse;
        String url;
        Map<String, String> headers;
        String payload;
        RecordingClient() { super(new OkHttpClient()); }
        @Override public String post(String url, Map<String, String> headers, String payload) {
            this.url = url; this.headers = headers; this.payload = payload; return postResponse;
        }
        @Override public String get(String url, Map<String, String> headers) {
            this.url = url; this.headers = headers; return getResponse;
        }
    }
}
