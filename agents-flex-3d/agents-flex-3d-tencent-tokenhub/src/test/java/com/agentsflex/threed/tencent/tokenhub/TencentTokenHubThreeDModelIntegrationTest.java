package com.agentsflex.threed.tencent.tokenhub;

import com.agentsflex.core.model.threed.GenerateThreeDRequest;
import com.agentsflex.core.model.threed.ThreeDAsset;
import com.agentsflex.core.model.threed.ThreeDResponse;
import com.agentsflex.core.model.threed.ThreeDTaskStatus;
import com.agentsflex.core.util.StringUtil;
import org.junit.Assume;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static org.junit.Assert.*;

/**
 * 使用 TokenHub 专用凭据验证真实的混元 3D 生成、状态轮询和文件下载。
 */
public class TencentTokenHubThreeDModelIntegrationTest {
    /**
     * 未指定已有任务时创建一个纯几何模型，等待成功后检查 GLB 文件头和声明长度。
     */
    @Test
    public void verifiesLiveGeometryTask() throws InterruptedException {
        String apiKey = System.getenv("TENCENT_TOKEN_HUB_API_KEY");
        if (!StringUtil.hasText(apiKey)) apiKey = System.getenv("TENCENT_TOKENHUB_API_KEY");
        Assume.assumeTrue("TokenHub API key required", StringUtil.hasText(apiKey));

        TencentTokenHubThreeDModelConfig config = new TencentTokenHubThreeDModelConfig();
        config.setApiKey(apiKey);
        TencentTokenHubThreeDModel model = new TencentTokenHubThreeDModel(config);
        // 允许重新验收已有任务，避免修复轮询或下载逻辑时重复计费。
        String taskId = System.getProperty("tokenhub.taskId");
        if (!StringUtil.hasText(taskId)) {
            GenerateThreeDRequest request = new GenerateThreeDRequest();
            request.setPrompt("A simple low-poly blue ceramic mug on a plain background");
            request.setTexture(false);
            ThreeDResponse submitted = model.generate(request);
            assertFalse("Submit failed: " + submitted.getErrorCode(), submitted.isError());
            taskId = submitted.getTaskId();
            assertTrue(StringUtil.hasText(taskId));
        }

        long deadline = System.currentTimeMillis() + config.getTimeoutMillis();
        ThreeDResponse result;
        do {
            result = model.getResult(taskId);
            assertEquals(taskId, result.getTaskId());
            assertFalse("Query failed: " + result.getErrorCode(), result.isError());
            assertNotEquals(ThreeDTaskStatus.UNKNOWN, result.getStatus());
            if (result.isTerminal()) break;
            Thread.sleep(config.getPollIntervalMillis());
        } while (System.currentTimeMillis() < deadline);
        assertEquals("Task " + taskId, ThreeDTaskStatus.SUCCEEDED, result.getStatus());
        assertFalse(result.getAssets().isEmpty());
        ThreeDAsset asset = result.getAssets().get(0);
        assertEquals("model/gltf-binary", asset.getMimeType());
        assertTrue(StringUtil.hasText(asset.getThumbnailUrl()));

        // 实际下载，排除签名过期、返回错误页面或文件截断的情况。
        byte[] bytes = asset.readBytes();
        assertNotNull(bytes);
        assertTrue(bytes.length > 20);
        ByteBuffer header = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        assertEquals(0x46546C67, header.getInt());
        assertEquals(2, header.getInt());
        assertEquals(bytes.length, header.getInt());
    }
}
