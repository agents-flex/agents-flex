package com.agentsflex.demo;

import com.agentsflex.asynctask.AsyncTask;
import com.agentsflex.asynctask.AsyncTaskManager;
import com.agentsflex.asynctask.AsyncTaskStatus;
import com.agentsflex.asynctask.AsyncTaskWorker;
import com.agentsflex.asynctask.handler.InMemoryAsyncTaskHandlerRegistry;
import com.agentsflex.asynctask.handler.ThreeDAsyncTaskHandler;
import com.agentsflex.asynctask.policy.ExponentialAsyncTaskRetryPolicy;
import com.agentsflex.asynctask.store.jdbc.JdbcAsyncTaskStore;
import com.agentsflex.asynctask.store.jdbc.JdbcAsyncTaskStoreConfig;
import com.agentsflex.core.model.image.Image;
import com.agentsflex.core.model.threed.BaseThreeDModel;
import com.agentsflex.core.model.threed.GenerateThreeDRequest;
import com.agentsflex.core.model.threed.ThreeDAsset;
import com.agentsflex.core.model.threed.ThreeDResponse;
import com.agentsflex.core.util.StringUtil;
import com.agentsflex.threed.aliyun.AliyunThreeDModel;
import com.agentsflex.threed.aliyun.AliyunThreeDModelConfig;
import com.agentsflex.threed.gitee.GiteeThreeDModel;
import com.agentsflex.threed.gitee.GiteeThreeDModelConfig;
import com.agentsflex.threed.meshy.MeshyThreeDModel;
import com.agentsflex.threed.meshy.MeshyThreeDModelConfig;
import com.agentsflex.threed.tencent.tokenhub.TencentTokenHubThreeDModel;
import com.agentsflex.threed.tencent.tokenhub.TencentTokenHubThreeDModelConfig;
import com.agentsflex.threed.tripo.TripoThreeDModel;
import com.agentsflex.threed.tripo.TripoThreeDModelConfig;
import com.agentsflex.threed.volcengine.VolcengineThreeDModel;
import com.agentsflex.threed.volcengine.VolcengineThreeDModelConfig;
import com.alibaba.fastjson2.JSON;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.junit.Assert.*;

/**
 * 显式选择一个服务商，验证真实的入库、生成、轮询、反序列化及模型文件下载。
 * 每次新建任务可能计费。传入 threed.resume 后仅恢复已有任务，不会重新提交。
 */
public class ThreeDAsyncTaskLiveIT {
    /** 可供图生 3D 接口直接下载的公开样例图。 */
    private static final String IMAGE =
        "https://asset.ark-doc-resources.cn/images/domain-models/seed3d_imageTo3d.png";

    /** 校验所选服务商的环境变量，错误中只报告变量名。 */
    private String required(String name) {
        String value = System.getenv(name);
        assertTrue("Missing " + name, StringUtil.hasText(value));
        return value.trim();
    }

    /** 只实例化指定平台的客户端，密钥不写入请求、数据库或日志。 */
    private BaseThreeDModel<?> model(String provider) {
        switch (provider) {
            case "gitee":
                GiteeThreeDModelConfig gitee = new GiteeThreeDModelConfig();
                gitee.setApiKey(required("GITEE_APIKEY"));
                return new GiteeThreeDModel(gitee);
            case "tencent":
                TencentTokenHubThreeDModelConfig tencent = new TencentTokenHubThreeDModelConfig();
                tencent.setApiKey(required("TENCENT_TOKEN_HUB_API_KEY"));
                return new TencentTokenHubThreeDModel(tencent);
            case "aliyun":
                AliyunThreeDModelConfig aliyun = new AliyunThreeDModelConfig();
                aliyun.setApiKey(required("DASHSCOPE_API_KEY"));
                aliyun.setWorkspaceId(required("DASHSCOPE_WORKSPACE_ID"));
                return new AliyunThreeDModel(aliyun);
            case "volcengine":
                VolcengineThreeDModelConfig ark = new VolcengineThreeDModelConfig();
                String keyName = StringUtil.hasText(System.getenv("ARK_API_KEY")) ? "ARK_API_KEY" : "VOLC_API_KEY";
                ark.setApiKey(required(keyName));
                return new VolcengineThreeDModel(ark);
            case "tripo":
                TripoThreeDModelConfig tripo = new TripoThreeDModelConfig();
                tripo.setApiKey(required("TRIPO_API_KEY"));
                return new TripoThreeDModel(tripo);
            case "meshy":
                MeshyThreeDModelConfig meshy = new MeshyThreeDModelConfig();
                meshy.setApiKey(required("MESHY_API_KEY"));
                return new MeshyThreeDModel(meshy);
            default:
                throw new IllegalArgumentException("Choose a provider with -Dthreed.live=<provider>");
        }
    }

    /** 按各平台支持的模式构造单次请求，尽量使用低分辨率几何模型。 */
    private GenerateThreeDRequest request(String provider) {
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        if ("volcengine".equals(provider) || "gitee".equals(provider)) {
            request.setReferenceImage(Image.ofUrl(IMAGE));
            request.addTargetFormat("glb");
            if ("gitee".equals(provider)) {
                request.setTexture(false);
                request.addOption("num_inference_steps", 5);
                request.addOption("octree_resolution", 128);
            } else {
                request.addOption("subdivisionlevel", "low");
            }
        } else {
            request.setPrompt("A simple low-poly wooden toy boat with a single sail, isolated object");
            if (!"aliyun".equals(provider)) request.setTexture(false);
        }
        return request;
    }

    /** 每个平台、每次新任务使用独立数据库，恢复时只打开指定任务的数据库。 */
    private JdbcAsyncTaskStore store(Path directory) {
        JdbcDataSource source = new JdbcDataSource();
        source.setURL("jdbc:h2:file:" + directory.toAbsolutePath().resolve("jobs"));
        JdbcAsyncTaskStoreConfig config = JdbcAsyncTaskStoreConfig.builder(source).build();
        config.schema().createIfNotExists();
        return config.store();
    }

    /** 从 JDBC 读取任务终态，再校验实际下载的 GLB，避免仅凭临时地址判定验收成功。 */
    @Test
    public void generatesAndVerifiesModel() throws Exception {
        String provider = System.getProperty("threed.live", "");
        BaseThreeDModel<?> client = model(provider);
        String resume = System.getProperty("threed.resume");
        Path base = Paths.get("target", "3d-live", provider);
        Files.createDirectories(base);
        if (resume != null) assertTrue("Invalid run id", resume.matches("run-[0-9]+"));
        Path directory = resume == null ? Files.createTempDirectory(base, "run-") : base.resolve(resume);
        Path receipt = directory.resolve("task-id");
        if (resume != null) assertTrue("No saved run for this provider", Files.isRegularFile(receipt));
        InMemoryAsyncTaskHandlerRegistry registry = new InMemoryAsyncTaskHandlerRegistry()
            .register(new ThreeDAsyncTaskHandler("3d:" + provider, client));
        JdbcAsyncTaskStore store = store(directory);
        AsyncTaskManager manager = new AsyncTaskManager(store, registry);
        ExponentialAsyncTaskRetryPolicy policy = new ExponentialAsyncTaskRetryPolicy(
            client.getConfig().getPollIntervalMillis(), 5000, 30000, 4);

        String id;
        try (AsyncTaskWorker worker = new AsyncTaskWorker("demo", store, registry, policy, 180000)) {
            if (resume == null) {
                id = manager.submit(request(provider), client.getConfig().getTimeoutMillis()).getId();
                Files.write(receipt, id.getBytes(StandardCharsets.UTF_8));
                System.out.println(provider + " resume with -Dthreed.resume=" + directory.getFileName());
                assertEquals(1, worker.submitDueTasks(1));
            } else {
                id = new String(Files.readAllBytes(receipt), StandardCharsets.UTF_8);
            }
            AsyncTask task = manager.get(id);
            assertNotNull(task);
            assertNotEquals(AsyncTaskStatus.PENDING_SUBMIT, task.getStatus());
            while (task.getStatus().isQueryable()) {
                System.out.println(provider + " " + task.getStatus() + " queries=" + task.getQueryCount()
                    + " errors=" + task.getConsecutiveErrors());
                // 仅示例主线程等待下一次调度，生产环境可由常驻 Worker 定时扫描。
                Thread.sleep(Math.max(1, task.getNextQueryAt() - store.currentTimeMillis()));
                assertEquals(1, worker.queryDueTasks(1));
                task = manager.get(id);
            }
            assertEquals(provider + " code=" + task.getErrorCode(), AsyncTaskStatus.SUCCEEDED, task.getStatus());
            assertTrue(task.getQueryCount() > 0);
            ThreeDResponse response = (ThreeDResponse) task.getResult();
            assertEquals(task.getQueryParams().getExternalTaskId(), response.getTaskId());
            assertFalse(response.getAssets().isEmpty());
            // 多格式响应的资产顺序不固定，优先选 GLB，Seed3D 则从压缩包中取出模型。
            ThreeDAsset asset = response.getAssets().stream()
                .filter(item -> "glb".equalsIgnoreCase(item.getFormat()))
                .findFirst().orElse(response.getAssets().get(0));
            byte[] bytes;
            try {
                bytes = asset.readBytes();
            } catch (RuntimeException error) {
                // 下载异常可能包含带签名的 URL，测试报告只保留错误类型。
                throw new AssertionError("Asset download failed: " + error.getClass().getSimpleName());
            }
            assertNotNull(bytes);
            if ("zip".equalsIgnoreCase(asset.getFormat())) bytes = unzipModel(bytes);
            verifyGlb(bytes);
            Files.write(directory.resolve(provider + ".glb"), bytes);
            System.out.println(provider + " verified GLB bytes=" + bytes.length
                + " queries=" + task.getQueryCount());
        }
    }

    /** 从 Seed3D 压缩包中仅读取 GLB 条目，绝不使用包内路径写文件。 */
    private byte[] unzipModel(byte[] bytes) throws IOException {
        try (ZipInputStream input = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            ZipEntry entry;
            while ((entry = input.getNextEntry()) != null) {
                if (!entry.getName().toLowerCase(Locale.ROOT).endsWith(".glb")) continue;
                ByteArrayOutputStream output = new ByteArrayOutputStream();
                byte[] buffer = new byte[8192];
                int count;
                while ((count = input.read(buffer)) != -1) {
                    assertTrue("GLB exceeds 256 MiB", output.size() + count <= 256 * 1024 * 1024);
                    output.write(buffer, 0, count);
                }
                return output.toByteArray();
            }
        }
        throw new IOException("Missing GLB in archive");
    }

    /** 校验 GLB 标识、版本、完整长度以及首个 JSON 块中的网格数据。 */
    private void verifyGlb(byte[] bytes) {
        assertTrue(bytes.length > 20);
        ByteBuffer header = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        assertEquals(0x46546C67, header.getInt());
        assertEquals(2, header.getInt());
        assertEquals(bytes.length, header.getInt());
        int length = header.getInt();
        assertEquals(0x4E4F534A, header.getInt());
        assertTrue(length > 0 && length <= header.remaining());
        String json = new String(bytes, 20, length, StandardCharsets.UTF_8);
        assertFalse(JSON.parseObject(json).getJSONArray("meshes").isEmpty());
    }
}
