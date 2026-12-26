package com.agentsflex.threed.volcengine;

import com.agentsflex.core.model.client.AgentsFlexHttpClient;
import com.agentsflex.core.model.image.Image;
import com.agentsflex.core.model.threed.GenerateThreeDRequest;
import com.agentsflex.core.model.threed.ThreeDTaskStatus;
import okhttp3.OkHttpClient;
import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.*;

public class VolcengineThreeDModelTest {
    @Test
    public void submitsImageTaskWithFormatAndSubdivisionCommands() {
        RecordingClient client = new RecordingClient();
        client.postResponse = "{\"id\":\"task-1\",\"model\":\"doubao-seed3d-2-0-260328\",\"status\":\"queued\"}";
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

    @Test
    public void parsesZipAssetAndProviderFormat() {
        RecordingClient client = new RecordingClient();
        client.getResponse = "{\"id\":\"task-1\",\"status\":\"succeeded\",\"fileformat\":\"obj\",\"content\":{\"file_url\":\"https://asset.test/model.zip\"}}";
        VolcengineThreeDModel model = new VolcengineThreeDModel(config(), client);
        com.agentsflex.core.model.threed.ThreeDResponse response = model.getResult("task-1");
        assertEquals(ThreeDTaskStatus.SUCCEEDED, response.getStatus());
        assertEquals("zip", response.getAssets().get(0).getFormat());
        assertEquals("application/zip", response.getAssets().get(0).getMimeType());
        assertEquals("obj", response.getMetadata("provider.fileFormat"));
        assertTrue(client.url.endsWith("/tasks/task-1"));
    }

    @Test
    public void rejectsTextMultiViewAndUnsupportedOptions() {
        VolcengineThreeDModel model = new VolcengineThreeDModel(config(), new RecordingClient());
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        assertTrue(model.generate(request).getErrorMessage().contains("requires an input image"));
        request.setReferenceImage(Image.ofUrl("https://example.test/a.png"));
        request.addReferenceImage(Image.ofUrl("https://example.test/b.png"));
        assertTrue(model.generate(request).getErrorMessage().contains("exactly one"));
        request.setReferenceImage(null);
        request.setReferenceImages(java.util.Collections.singletonList(Image.ofUrl("https://example.test/a.png")));
        request.addOption("unrecognized", true);
        assertTrue(model.generate(request).getErrorMessage().contains("Unsupported Volcengine Seed3D option"));
    }

    private VolcengineThreeDModelConfig config() {
        VolcengineThreeDModelConfig config = new VolcengineThreeDModelConfig();
        config.setApiKey("test-key");
        return config;
    }

    private static class RecordingClient extends AgentsFlexHttpClient {
        String postResponse;
        String getResponse;
        String url;
        String payload;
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
