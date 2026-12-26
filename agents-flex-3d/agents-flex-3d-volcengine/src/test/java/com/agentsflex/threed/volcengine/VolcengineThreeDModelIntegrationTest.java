package com.agentsflex.threed.volcengine;

import com.agentsflex.core.model.image.Image;
import com.agentsflex.core.model.threed.GenerateThreeDRequest;
import com.agentsflex.core.model.threed.ThreeDResponse;
import com.agentsflex.core.model.threed.ThreeDTaskStatus;
import org.junit.Assume;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * VolcengineThreeDModelIntegrationTest，覆盖对应 3D 功能的自动化验证场景。
 */
public class VolcengineThreeDModelIntegrationTest {
    /**
     * 使用可用凭据提交真实 Seed3D 图片生成任务并验证初始状态。
     */
    @Test
    public void submitsLiveImageToThreeDTaskWhenCredentialsAreAvailable() {
        String apiKey = System.getenv("ARK_API_KEY");
        if (apiKey == null || apiKey.trim().isEmpty()) apiKey = System.getenv("VOLC_API_KEY");
        Assume.assumeTrue(
            "ARK_API_KEY or VOLC_API_KEY is required for live test",
            apiKey != null && !apiKey.trim().isEmpty());

        VolcengineThreeDModelConfig config = new VolcengineThreeDModelConfig();
        config.setApiKey(apiKey);
        VolcengineThreeDModel model = new VolcengineThreeDModel(config);
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        request.setReferenceImage(
            Image.ofUrl(
                "https://asset.ark-doc-resources.cn/images/domain-models/seed3d_imageTo3d.png"));
        request.addTargetFormat("GLB");
        ThreeDResponse response = model.generate(request);
        assertNotNull(response);
        assertNotNull(response.getTaskId());
        assertFalse(
            "Live task submission failed: "
                + response.getErrorCode()
                + ": "
                + response.getErrorMessage(),
            response.isError());
        ThreeDResponse latest = model.getResult(response.getTaskId());
        assertNotNull(latest);
        assertEquals(response.getTaskId(), latest.getTaskId());
        assertTrue(
            "Unexpected live query state "
                + latest.getStatus()
                + ", error="
                + latest.getErrorCode()
                + ": "
                + latest.getErrorMessage()
                + ", providerResponse="
                + latest.getMetadata("provider.response"),
            latest.getStatus() != ThreeDTaskStatus.UNKNOWN);
    }
}
