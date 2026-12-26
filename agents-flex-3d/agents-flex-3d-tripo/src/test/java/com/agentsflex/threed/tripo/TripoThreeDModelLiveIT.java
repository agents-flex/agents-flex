package com.agentsflex.threed.tripo;

import com.agentsflex.core.model.threed.GenerateThreeDRequest;
import com.agentsflex.core.model.threed.ThreeDResponse;
import com.agentsflex.core.model.threed.ThreeDTaskStatus;
import com.agentsflex.core.util.StringUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

import static org.junit.Assert.*;

/**
 * 可选的官方服务验收用例。默认 Maven 单元测试不执行此类，显式启用后才会访问 Tripo。
 */
public class TripoThreeDModelLiveIT {
    /**
     * 提交纯几何文生任务或复用已有任务，轮询至成功后下载并检查 GLB 文件结构和网格。
     */
    @Test
    public void verifiesLiveTextToModel() throws InterruptedException {
        assertTrue("Enable explicitly with -Dtripo.live=true", Boolean.getBoolean("tripo.live"));
        String key = System.getenv("TRIPO_API_KEY");
        assertTrue("TRIPO_API_KEY required", StringUtil.hasText(key));
        TripoThreeDModelConfig config = new TripoThreeDModelConfig();
        config.setApiKey(key);
        TripoThreeDModel model = new TripoThreeDModel(config);
        String taskId = System.getProperty("tripo.taskId");
        if (!StringUtil.hasText(taskId)) {
            GenerateThreeDRequest request = new GenerateThreeDRequest();
            request.setPrompt("A simple blue ceramic mug with a round handle");
            request.setTexture(false);
            ThreeDResponse submitted = model.generate(request);
            assertFalse("Submission failed: " + submitted.getErrorCode(), submitted.isError());
            taskId = submitted.getTaskId();
            assertTrue(StringUtil.hasText(taskId));
            // 只输出任务编号，便于超时后续查，避免公开密钥或带签名的资产地址。
            System.out.println("Reuse with -Dtripo.taskId=" + taskId);
        }

        long deadline = System.currentTimeMillis() + config.getTimeoutMillis();
        ThreeDResponse result;
        do {
            result = model.getResult(taskId);
            assertFalse("Query failed: " + result.getErrorCode(), result.isError());
            assertEquals(taskId, result.getTaskId());
            if (result.isTerminal()) break;
            Thread.sleep(config.getPollIntervalMillis());
        } while (System.currentTimeMillis() < deadline);
        assertEquals(ThreeDTaskStatus.SUCCEEDED, result.getStatus());
        assertEquals(1, result.getAssets().size());

        // 校验二进制魔数、版本、总长度及首个 JSON 数据块，排除错误页或截断的模型。
        byte[] bytes = result.getAssets().get(0).readBytes();
        assertNotNull(bytes);
        assertTrue(bytes.length > 20);
        ByteBuffer header = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        assertEquals(0x46546C67, header.getInt());
        assertEquals(2, header.getInt());
        assertEquals(bytes.length, header.getInt());
        int length = header.getInt();
        assertEquals(0x4E4F534A, header.getInt());
        assertTrue(length > 0 && length <= header.remaining());
        JSONObject scene = JSON.parseObject(new String(bytes, 20, length, StandardCharsets.UTF_8));
        assertNotNull(scene.getJSONArray("meshes"));
        assertFalse(scene.getJSONArray("meshes").isEmpty());
    }
}
