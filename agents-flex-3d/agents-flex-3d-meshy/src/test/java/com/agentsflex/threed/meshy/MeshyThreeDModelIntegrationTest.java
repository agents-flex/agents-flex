package com.agentsflex.threed.meshy;

import com.agentsflex.core.model.threed.GenerateThreeDRequest;
import com.agentsflex.core.model.threed.ThreeDResponse;
import com.agentsflex.core.model.threed.ThreeDTaskStatus;
import org.junit.Assume;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * MeshyThreeDModelIntegrationTest，覆盖对应 3D 功能的自动化验证场景。
 */
public class MeshyThreeDModelIntegrationTest {
    /**
     * 使用可用凭据提交真实文本生成任务并查询任务结果。
     */
    @Test
    public void submitsAndQueriesLiveTextToThreeDTaskWhenCredentialsAreAvailable() {
        String apiKey = System.getenv("MESHY_API_KEY");
        Assume.assumeTrue(
            "MESHY_API_KEY is required for live test", apiKey != null && !apiKey.trim().isEmpty());
        MeshyThreeDModelConfig config = new MeshyThreeDModelConfig();
        config.setApiKey(apiKey);
        MeshyThreeDModel model = new MeshyThreeDModel(config);
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        request.setPrompt("A simple low-poly blue ceramic mug, isolated on a plain background");
        request.setTexture(false);
        ThreeDResponse submitted = model.generate(request);
        assertNotNull(submitted.getTaskId());
        assertFalse(
            "Meshy task submission failed: "
                + submitted.getErrorCode()
                + ": "
                + submitted.getErrorMessage(),
            submitted.isError());
        ThreeDResponse latest = model.getResult(submitted.getTaskId());
        assertNotNull(latest);
        assertEquals(submitted.getTaskId(), latest.getTaskId());
        assertNotEquals(ThreeDTaskStatus.UNKNOWN, latest.getStatus());
    }
}
