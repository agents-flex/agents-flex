package com.agentsflex.threed.tencent.tokenhub;

import com.agentsflex.core.model.threed.GenerateThreeDRequest;
import com.agentsflex.core.model.threed.ThreeDResponse;
import com.agentsflex.core.model.threed.ThreeDTaskStatus;
import org.junit.Assume;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * TencentTokenHubThreeDModelIntegrationTest，覆盖对应 3D 功能的自动化验证场景。
 */
public class TencentTokenHubThreeDModelIntegrationTest {
    /**
     * 使用可用凭据提交真实混元 3D 任务并查询状态。
     */
    @Test
    public void submitsAndQueriesLiveThreeDTaskWhenCredentialsAreAvailable() {
        String apiKey = System.getenv("TENCENT_TOKENHUB_API_KEY");
        Assume.assumeTrue(
            "TENCENT_TOKENHUB_API_KEY is required for live test",
            apiKey != null && !apiKey.trim().isEmpty());
        TencentTokenHubThreeDModelConfig config = new TencentTokenHubThreeDModelConfig();
        config.setApiKey(apiKey);
        TencentTokenHubThreeDModel model = new TencentTokenHubThreeDModel(config);
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        request.setPrompt("A simple low-poly blue ceramic mug on a plain background");
        request.setTexture(false);
        ThreeDResponse submitted = model.generate(request);
        assertNotNull(submitted.getTaskId());
        assertFalse(
            "TokenHub task submission failed: "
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
