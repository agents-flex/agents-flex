package com.agentsflex.core.model.threed;

import com.agentsflex.core.model.image.Image;
import org.junit.Test;

import static org.junit.Assert.*;

public class ThreeDModelTest {
    @Test
    public void infersTextSingleAndMultiViewModes() {
        FakeModel model = new FakeModel();
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        assertEquals(ThreeDGenerationMode.TEXT_TO_3D, model.generate(request).getStatus() == ThreeDTaskStatus.SUBMITTED ? model.mode : null);
        request.setReferenceImage(Image.ofUrl("https://example.test/a.png"));
        model.generate(request);
        assertEquals(ThreeDGenerationMode.IMAGE_TO_3D, model.mode);
        request.addReferenceImage(Image.ofUrl("https://example.test/b.png"));
        model.generate(request);
        assertEquals(ThreeDGenerationMode.MULTIVIEW_TO_3D, model.mode);
    }

    @Test
    public void validatesExplicitModeInputs() {
        FakeModel model = new FakeModel();
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        request.setGenerationMode(ThreeDGenerationMode.IMAGE_TO_3D);
        ThreeDResponse response = model.generate(request);
        assertTrue(response.isError());
        assertTrue(response.getErrorMessage().contains("exactly one"));
    }

    @Test
    public void pollsUntilTerminalAndTimesOutLocally() {
        FakeModel model = new FakeModel();
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        ThreeDResponse response = model.generateAndWait(request, 1000, 1);
        assertEquals(ThreeDTaskStatus.SUCCEEDED, response.getStatus());
        assertEquals(2, model.polls);
        model.complete = false;
        response = model.generateAndWait(request, 10, 1);
        assertEquals(ThreeDTaskStatus.TIMED_OUT, response.getStatus());
        assertEquals("task-1", response.getTaskId());
    }

    private static class FakeModel extends BaseThreeDModel<BaseThreeDConfig> {
        private ThreeDGenerationMode mode;
        private int polls;
        private boolean complete = true;
        FakeModel() { super(new BaseThreeDConfig()); config.setModel("test-model"); }
        @Override protected ThreeDResponse doGenerate(GenerateThreeDRequest request, ThreeDGenerationMode mode, String model) {
            this.mode = mode;
            ThreeDResponse response = new ThreeDResponse();
            response.setTaskId("task-1");
            response.setStatus(ThreeDTaskStatus.SUBMITTED);
            return response;
        }
        @Override public ThreeDResponse getResult(String taskId) {
            polls++;
            ThreeDResponse response = new ThreeDResponse();
            response.setTaskId(taskId);
            response.setStatus(complete && polls % 2 == 0 ? ThreeDTaskStatus.SUCCEEDED : ThreeDTaskStatus.RUNNING);
            return response;
        }
    }
}
