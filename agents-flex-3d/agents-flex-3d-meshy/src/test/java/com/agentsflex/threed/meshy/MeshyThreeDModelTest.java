package com.agentsflex.threed.meshy;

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

public class MeshyThreeDModelTest {
    @Test
    public void submitsTextTaskWithModelAndFormats() {
        RecordingClient client = new RecordingClient();
        client.postResponse = "{\"id\":\"task-text\",\"status\":\"PENDING\"}";
        MeshyThreeDModel model = new MeshyThreeDModel(config(), client);
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        request.setPrompt("a small wooden sailboat");
        request.setNegativePrompt("no people");
        request.addTargetFormat("GLB");
        request.addTargetFormat("OBJ");
        ThreeDResponse response = model.generate(request);
        assertEquals("response=" + response.getErrorCode() + ":" + response.getErrorMessage(), "task-text", response.getTaskId());
        assertEquals(ThreeDTaskStatus.QUEUED, response.getStatus());
        assertEquals("https://api.meshy.ai/openapi/v2/text-to-3d", client.url);
        assertEquals("Bearer test-key", client.headers.get("Authorization"));
        assertTrue(client.payload.contains("\"ai_model\":\"latest\""));
        assertTrue(client.payload.contains("\"target_formats\":[\"glb\",\"obj\"]"));
        assertTrue(client.payload.contains("\"should_texture\":true"));
    }

    @Test
    public void submitsImageTaskAndParsesMultiFormatTaskResult() {
        RecordingClient client = new RecordingClient();
        client.postResponse = "{\"id\":\"task-image\",\"status\":\"PENDING\"}";
        client.getResponse = "{\"id\":\"task-image\",\"status\":\"SUCCEEDED\",\"output\":{\"thumbnail_url\":\"https://asset.test/thumb.png\",\"model_urls\":{\"glb\":\"https://asset.test/model.glb\",\"obj\":\"https://asset.test/model.obj\"}}}";
        MeshyThreeDModel model = new MeshyThreeDModel(config(), client);
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        request.setReferenceImage(Image.ofUrl("https://example.test/boat.png"));
        request.setTexture(false);
        request.addTargetFormat("GLB");
        assertEquals("task-image", model.generate(request).getTaskId());
        assertEquals("https://api.meshy.ai/openapi/v2/image-to-3d", client.url);
        assertTrue(client.payload.contains("\"image_url\":\"https://example.test/boat.png\""));
        ThreeDResponse result = model.getResult("task-image");
        assertEquals(ThreeDTaskStatus.SUCCEEDED, result.getStatus());
        assertEquals(2, result.getAssets().size());
        assertEquals("model/gltf-binary", result.getAssets().get(0).getMimeType());
        assertEquals("https://asset.test/thumb.png", result.getAssets().get(0).getThumbnailUrl());
        assertTrue(client.url.endsWith("/openapi/v2/tasks/task-image"));
    }

    @Test
    public void rejectsMultiviewAndMapsProviderFailure() {
        MeshyThreeDModel model = new MeshyThreeDModel(config(), new RecordingClient());
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        request.setGenerationMode(ThreeDGenerationMode.MULTIVIEW_TO_3D);
        request.addReferenceImage(Image.ofUrl("https://example.test/a.png"));
        request.addReferenceImage(Image.ofUrl("https://example.test/b.png"));
        assertTrue(model.generate(request).getErrorMessage().contains("single-image"));

        RecordingClient client = new RecordingClient();
        client.getResponse = "{\"id\":\"bad-task\",\"status\":\"FAILED\",\"task_error\":{\"code\":\"SAFETY\",\"message\":\"rejected\"}}";
        ThreeDResponse failed = new MeshyThreeDModel(config(), client).getResult("bad-task");
        assertTrue(failed.isError());
        assertEquals("SAFETY", failed.getErrorCode());
        assertEquals("rejected", failed.getErrorMessage());
    }

    private MeshyThreeDModelConfig config() {
        MeshyThreeDModelConfig config = new MeshyThreeDModelConfig();
        config.setApiKey("test-key");
        return config;
    }

    private static class RecordingClient extends AgentsFlexHttpClient {
        String postResponse, getResponse, url, payload;
        Map<String, String> headers;
        RecordingClient() { super(new OkHttpClient()); }
        @Override public String post(String url, Map<String, String> headers, String payload) {
            this.url = url; this.headers = headers; this.payload = payload; return postResponse;
        }
        @Override public String get(String url, Map<String, String> headers) {
            this.url = url; this.headers = headers; return getResponse;
        }
    }
}
