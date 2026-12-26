package com.agentsflex.threed.aliyun;

import com.agentsflex.core.model.threed.GenerateThreeDRequest;
import com.agentsflex.core.model.threed.ThreeDResponse;
import com.agentsflex.core.model.threed.ThreeDTaskStatus;
import org.junit.Assume;
import org.junit.Test;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * AliyunThreeDModelIntegrationTest，覆盖对应 3D 功能的自动化验证场景。
 */
public class AliyunThreeDModelIntegrationTest {
    /**
     * 验证 submitsLiveTextToThreeDTaskWhenCredentialsAreAvailable 对应的服务适配器行为和返回结果。
     */
    @Test
    public void submitsLiveTextToThreeDTaskWhenCredentialsAreAvailable() {
        String apiKey = System.getenv("DASHSCOPE_API_KEY");
        String workspaceId = System.getenv("DASHSCOPE_WORKSPACE_ID");
        Assume.assumeTrue(
            "DASHSCOPE_API_KEY and DASHSCOPE_WORKSPACE_ID are required for live test",
            apiKey != null
                && !apiKey.trim().isEmpty()
                && workspaceId != null
                && !workspaceId.trim().isEmpty());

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
        assertTrue(
            response.getStatus() == ThreeDTaskStatus.QUEUED
                || response.getStatus() == ThreeDTaskStatus.RUNNING
                || response.getStatus() == ThreeDTaskStatus.SUBMITTED);
    }
}
