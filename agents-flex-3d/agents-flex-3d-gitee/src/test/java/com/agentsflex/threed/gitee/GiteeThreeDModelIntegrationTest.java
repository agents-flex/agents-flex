package com.agentsflex.threed.gitee;

import com.agentsflex.core.model.image.Image;
import com.agentsflex.core.model.threed.GenerateThreeDRequest;
import com.agentsflex.core.model.threed.ThreeDAsset;
import com.agentsflex.core.model.threed.ThreeDResponse;
import com.agentsflex.core.model.threed.ThreeDTaskStatus;
import com.agentsflex.core.util.StringUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import org.junit.Assume;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

import static org.junit.Assert.*;

/**
 * 使用真实平台凭据逐模型验证创建、轮询与下载。可传入已有任务号，避免重复计费。
 */
public class GiteeThreeDModelIntegrationTest {
    /**
     * 使用低分辨率、无纹理配置验证混元图生模型及 GLB 下载。
     */
    @Test
    public void verifiesHunyuan() throws InterruptedException {
        GenerateThreeDRequest request = request(GiteeThreeDModels.HUNYUAN_3D_2);
        request.setTexture(false);
        request.addOption("num_inference_steps", 5);
        request.addOption("octree_resolution", 128);
        request.addOption("guidance_scale", 5);
        verify(request, "glb");
    }

    /**
     * 只提供参考图，不填写推理参数，验证默认混元模型是否生成带纹理的 GLB。
     */
    @Test
    public void verifiesHunyuanTexture() throws InterruptedException {
        GenerateThreeDRequest request = request(GiteeThreeDModels.HUNYUAN_3D_2);
        request.setSeed(null);
        verify(request, "glb");
    }

    /**
     * 验证 Hi3DGen 的 GLB 导出模式。
     */
    @Test
    public void verifiesHi3DGenGlb() throws InterruptedException {
        verify(request(GiteeThreeDModels.HI_3D_GEN), "glb");
    }

    /**
     * 验证 Hi3DGen 的 STL 导出模式。
     */
    @Test
    public void verifiesHi3DGenStl() throws InterruptedException {
        verify(request(GiteeThreeDModels.HI_3D_GEN), "stl");
    }

    /**
     * 以平台示例的渲染图模式验证 Idol 的高斯泼溅输出。
     */
    @Test
    public void verifiesIdol() throws InterruptedException {
        GenerateThreeDRequest request = request(GiteeThreeDModels.IDOL);
        request.setSeed(42);
        request.addOption("mode", "synthetic");
        request.addOption("steps", 50);
        request.addOption("num_gaussians", 262144);
        request.addOption("cfg_strength", 3);
        request.addOption("rescale_t", 3);
        request.addOption("crop_margin", -1);
        verify(request, "ply");
    }

    /**
     * 所有模型使用相同的公开参考图，便于比较服务端的输出类型。
     */
    private GenerateThreeDRequest request(String model) {
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        request.setModel(model);
        request.setReferenceImage(
            Image.ofUrl("https://asset.ark-doc-resources.cn/images/domain-models/seed3d_imageTo3d.png"));
        request.setSeed(1234);
        return request;
    }

    /**
     * 未提供历史任务号时提交一次真实请求，等待任务到达终态并校验文件实际内容。
     */
    private void verify(GenerateThreeDRequest request, String format) throws InterruptedException {
        // 普通构建即使带有其他 Gitee 服务的密钥，也不应自动生成计费任务。
        Assume.assumeTrue("Enable with -Dgitee.live=true", Boolean.getBoolean("gitee.live"));
        String key = System.getenv("GITEE_APIKEY");
        assertTrue("GITEE_APIKEY required", StringUtil.hasText(key));
        GiteeThreeDModelConfig config = new GiteeThreeDModelConfig();
        config.setApiKey(key);
        GiteeThreeDModel model = new GiteeThreeDModel(config);
        boolean textured = GiteeThreeDModels.HUNYUAN_3D_2.equals(request.getModel())
            && !Boolean.FALSE.equals(request.getTexture());
        String name = request.getModel() + (textured ? ".texture." : ".") + format;
        String taskId = System.getProperty("gitee.task." + name);
        if (!StringUtil.hasText(taskId)) {
            request.addTargetFormat(format);
            ThreeDResponse submitted = model.generate(request);
            assertFalse("Submit failed: " + submitted.getErrorCode(), submitted.isError());
            taskId = submitted.getTaskId();
            assertTrue(StringUtil.hasText(taskId));
            System.out.println("Reuse this task with -Dgitee.task." + name + "=" + taskId);
        }

        long deadline = System.currentTimeMillis() + config.getTimeoutMillis();
        ThreeDResponse result;
        do {
            result = model.getResult(taskId);
            assertFalse(name + " query failed: " + result.getErrorCode() + " " + result.getErrorMessage(),
                result.isError());
            assertEquals(taskId, result.getTaskId());
            assertNotEquals(ThreeDTaskStatus.UNKNOWN, result.getStatus());
            if (result.isTerminal()) break;
            Thread.sleep(config.getPollIntervalMillis());
        } while (System.currentTimeMillis() < deadline);
        assertEquals(name, ThreeDTaskStatus.SUCCEEDED, result.getStatus());
        assertEquals(1, result.getAssets().size());
        ThreeDAsset asset = result.getAssets().get(0);
        assertEquals(format, asset.getFormat());
        byte[] bytes = asset.readBytes();
        assertNotNull(bytes);
        assertTrue(bytes.length > 84);
        ByteBuffer header = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        if ("glb".equals(format)) {
            assertEquals(0x46546C67, header.getInt());
            assertEquals(2, header.getInt());
            assertEquals(bytes.length, header.getInt());
            // GLB 的首个数据块必须为 JSON。检查网格与纹理声明，避免只验证文件扩展名。
            int length = header.getInt();
            assertEquals(0x4E4F534A, header.getInt());
            assertTrue(length > 0 && length <= header.remaining());
            JSONObject scene = JSON.parseObject(new String(bytes, 20, length, StandardCharsets.UTF_8));
            assertFalse(scene.getJSONArray("meshes").isEmpty());
            if (textured) {
                assertNotNull("Missing textures", scene.getJSONArray("textures"));
                assertFalse(scene.getJSONArray("textures").isEmpty());
            }
        } else if ("stl".equals(format)) {
            // 二进制 STL 在 80 字节头部后声明三角面数，每个三角面占 50 字节。
            assertEquals(bytes.length, 84L + 50L * header.getInt(80));
        } else {
            String prefix = new String(bytes, 0, Math.min(bytes.length, 2048), StandardCharsets.US_ASCII);
            assertTrue(prefix.startsWith("ply"));
            assertTrue(prefix.contains("element vertex "));
            assertTrue(prefix.contains("end_header"));
        }
    }
}
