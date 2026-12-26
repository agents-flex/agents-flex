package com.agentsflex.threed.aliyun;

import com.agentsflex.core.model.threed.GenerateThreeDRequest;
import com.agentsflex.core.model.threed.ThreeDResponse;
import com.agentsflex.core.model.threed.ThreeDTaskStatus;
import org.junit.Assume;
import org.junit.Test;

import static org.junit.Assert.*;

/** Live API smoke test. It submits one billable task when credentials are configured. */
public class AliyunThreeDModelIntegrationTest {
    @Test
    public void submitsLiveTextToThreeDTaskWhenCredentialsAreAvailable() {
        String apiKey = System.getenv("DASHSCOPE_API_KEY");
        String workspaceId = System.getenv("DASHSCOPE_WORKSPACE_ID");
        Assume.assumeTrue("DASHSCOPE_API_KEY and DASHSCOPE_WORKSPACE_ID are required for live test",
            apiKey != null && !apiKey.trim().isEmpty() && workspaceId != null && !workspaceId.trim().isEmpty());

        AliyunThreeDModelConfig config = new AliyunThreeDModelConfig();
        config.setApiKey(apiKey);
        config.setWorkspaceId(workspaceId);
        config.setModel(AliyunThreeDModels.TRIPO_P1_0);
        AliyunThreeDModel model = new AliyunThreeDModel(config);
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        request.setPrompt("A simple low-poly wooden toy boat, isolated object, plain background");
        ThreeDResponse response = model.generate(request);
        assertNotNull(response);
        assertNotNull(response.getTaskId());
        assertTrue(response.getStatus() == ThreeDTaskStatus.QUEUED || response.getStatus() == ThreeDTaskStatus.RUNNING || response.getStatus() == ThreeDTaskStatus.SUBMITTED);
    }
}
