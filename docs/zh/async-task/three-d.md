# 3D 模型异步任务

`ThreeDAsyncTaskHandler` 将 [3D 资源生成](../3d/3d-generation) 接口 `ThreeDModel` 接入异步任务框架。业务接口调用 `manager.submit()` 保存请求并返回框架任务 ID。Worker 调用一次 `generate()`，受理后按调度策略调用 `getResult()`。查询重试和进程重启都沿用原来的供应商任务编号。

## 接入 Gitee AI 图生 3D

示例使用 [Gitee AI（模力方舟）](../3d/gitee-validation) 和 [JDBC Store](./store)。JDBC 模块会引入 `agents-flex-async-task`。应用需要提供已配置驱动的 `DataSource`，并从环境变量 `GITEE_APIKEY` 读取凭据。

```xml
<dependency>
    <groupId>com.agentsflex</groupId>
    <artifactId>agents-flex-async-task-store-jdbc</artifactId>
    <version>${agents-flex.version}</version>
</dependency>
<dependency>
    <groupId>com.agentsflex</groupId>
    <artifactId>agents-flex-3d-gitee</artifactId>
    <version>${agents-flex.version}</version>
</dependency>
```

在应用启动时创建一个服务实例，应用关闭时调用 `close()`。各 Worker 使用不同的 `workerId`，并共享同一份任务表和相同的 Handler 注册键。示例自动建表，生产环境可改用数据库迁移脚本。

```java
import com.agentsflex.asynctask.AsyncTask;
import com.agentsflex.asynctask.AsyncTaskManager;
import com.agentsflex.asynctask.AsyncTaskStatus;
import com.agentsflex.asynctask.AsyncTaskWorker;
import com.agentsflex.asynctask.handler.InMemoryAsyncTaskHandlerRegistry;
import com.agentsflex.asynctask.handler.ThreeDAsyncTaskHandler;
import com.agentsflex.asynctask.policy.ExponentialAsyncTaskRetryPolicy;
import com.agentsflex.asynctask.store.AsyncTaskStore;
import com.agentsflex.asynctask.store.jdbc.JdbcAsyncTaskStoreConfig;
import com.agentsflex.core.model.image.Image;
import com.agentsflex.core.model.threed.GenerateThreeDRequest;
import com.agentsflex.core.model.threed.ThreeDAsset;
import com.agentsflex.core.model.threed.ThreeDResponse;
import com.agentsflex.threed.gitee.GiteeThreeDModel;
import com.agentsflex.threed.gitee.GiteeThreeDModelConfig;

import javax.sql.DataSource;
import java.io.File;

/** 用共享数据库跟踪图生 3D 任务，服务实例随应用启动和关闭。 */
public final class ThreeDJobs implements AutoCloseable {
    /** 负责业务端的入队和快照读取。 */
    private final AsyncTaskManager manager;
    /** 后台领取到期的提交和查询任务。 */
    private final AsyncTaskWorker worker;

    /** 注册模型并启动轮询。每个运行实例使用独立的 Worker 标识。 */
    public ThreeDJobs(DataSource dataSource, String workerId) {
        JdbcAsyncTaskStoreConfig jdbc = JdbcAsyncTaskStoreConfig.builder(dataSource).build();
        jdbc.schema().createIfNotExists();
        AsyncTaskStore store = jdbc.store();

        GiteeThreeDModelConfig config = new GiteeThreeDModelConfig();
        config.setApiKey(System.getenv("GITEE_APIKEY"));
        GiteeThreeDModel model = new GiteeThreeDModel(config);
        InMemoryAsyncTaskHandlerRegistry registry = new InMemoryAsyncTaskHandlerRegistry()
            .register(new ThreeDAsyncTaskHandler("3d:gitee", model));

        manager = new AsyncTaskManager(store, registry);
        // 正常查询间隔 10 秒，异常时从 5 秒开始退避，最多重试 4 次。
        ExponentialAsyncTaskRetryPolicy policy =
            new ExponentialAsyncTaskRetryPolicy(10_000, 5_000, 30_000, 4);
        worker = new AsyncTaskWorker(workerId, store, registry, policy, 180_000);
        worker.start(1_000, 1);
    }

    /** 保存请求后立即返回框架任务 ID，30 分钟时限包含排队时间。 */
    public String submit(String imageUrl) {
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        request.setReferenceImage(Image.ofUrl(imageUrl));
        request.addTargetFormat("glb");
        return manager.submit(request, 1_800_000).getId();
    }

    /** 读取最新快照，找不到任务时返回 null。 */
    public AsyncTask get(String id) {
        return manager.get(id);
    }

    /** 由业务侧在任务成功后调用一次，将 GLB 保存到可信的本地路径。 */
    public void saveGlb(String id, File destination) {
        AsyncTask task = get(id);
        if (task == null || task.getStatus() != AsyncTaskStatus.SUCCEEDED) {
            throw new IllegalStateException("任务不存在或尚未成功");
        }
        ThreeDResponse response = (ThreeDResponse) task.getResult();
        // 供应商可能返回多种文件，按格式选择目标资产。
        for (ThreeDAsset asset : response.getAssets()) {
            if ("glb".equalsIgnoreCase(asset.getFormat())) {
                asset.writeToFile(destination);
                return;
            }
        }
        throw new IllegalStateException("响应中没有独立的 GLB 文件");
    }

    /** 停止后台扫描，已保存的任务可由后续 Worker 继续跟踪。 */
    @Override
    public void close() {
        worker.close();
    }
}
```

`worker.start(1_000, 1)` 每轮结束后等待 1 秒再扫描，每轮最多提交和查询各一个任务。首次查询在受理后即可执行，后续查询按重试策略调度。租约应长于一次供应商请求可能耗费的时间。请在资产链接过期前下载文件，限制任务表的访问权限，避免把签名地址写入日志。

## 输入和多平台路由

- 文生 3D 使用 `request.setPrompt(...)`，选择支持文本生成的模型。
- 单图使用 `setReferenceImage(Image.ofUrl(...))`。多视图使用 `addReferenceImage(...)`，按所选模型要求排列。Tripo 的缺失视角可以保留 `null` 占位。
- 参考图必须使用 Worker 和供应商可访问的 HTTP(S) 地址，且有效期应覆盖排队和取图。入库前会拒绝内嵌账号密码、Base64 和字节缓存。Handler 只校验 URL 语法，应用应自行检查来源和访问权限。

同一个注册表可以绑定多个 `ThreeDModel`。只有一个候选时，Manager 会按 `GenerateThreeDRequest` 自动选择。多个候选时，可配置 `AsyncTaskHandlerSelector` 按输入和模型能力路由，也可用下方代码替换示例中的提交语句，明确指定平台。

```java
com.agentsflex.asynctask.AsyncTaskOptions options = new com.agentsflex.asynctask.AsyncTaskOptions();
options.setHandlerKey("3d:gitee");
return manager.submit(request, 1_800_000, options).getId();
```

最终选择的键会写入任务。重启时使用同一数据库，并将原键绑定到同一平台、账号和查询端点。业务端继续用框架 ID 调用 `get(id)`，无需再次提交。不要把 API Key 放入请求参数或业务元数据。

## 状态和异常

| 供应商响应或事件 | 框架处理 |
| --- | --- |
| `SUBMITTED` | 保存远端任务编号，进入 `SUBMITTED` |
| `QUEUED`、`RUNNING`、无错误的 `UNKNOWN` | 进入 `RUNNING`，继续查询 |
| `SUCCEEDED` | 保存包含全部资产和元数据的 `ThreeDResponse`，同步成功时无需查询 |
| `FAILED`、`CANCELED` | 保留终态和供应商错误信息，停止查询 |
| `TIMED_OUT` 或超过跟踪时限 | 进入 `TRACKING_TIMED_OUT` |
| 提交抛出异常、返回空响应或非终态缺少任务编号 | 进入 `SUBMIT_UNKNOWN`，需核对远端记录，避免重复计费 |
| 查询抛出异常、返回空响应或非终态携带错误 | 按策略退避重试，耗尽重试次数后失败 |

`manager.cancel(id)` 请求停止本地跟踪。取消和超时都不能保证远端生成停止或费用退回。若进程在提交期间中断，任务可能停在 `SUBMITTING`，应先核查供应商侧记录。

## 运行真实验收

仓库中的 `demos/three-d-async-task-demo` 使用文件型 H2 保存任务。普通 `mvn test` 不执行 `ThreeDAsyncTaskLiveIT`。运行前将选中平台的配置导出为环境变量，测试不会自动读取 `.env`。

| `threed.live` | 示例输入 | 环境变量 |
| --- | --- | --- |
| `gitee` | 单图 | `GITEE_APIKEY` |
| `volcengine` | 单图 | `ARK_API_KEY` 或 `VOLC_API_KEY` |
| `tencent` | 文本 | `TENCENT_TOKEN_HUB_API_KEY` |
| `aliyun` | 文本 | `DASHSCOPE_API_KEY`、`DASHSCOPE_WORKSPACE_ID` |
| `tripo` | 文本 | `TRIPO_API_KEY` |
| `meshy` | 文本 | `MESHY_API_KEY` |

从仓库根目录执行。**不带 `threed.resume` 的每次运行都会尝试创建新任务，可能计费。**

```bash
mvn -pl :three-d-async-task-demo -am test \
  -Dsurefire.failIfNoSpecifiedTests=false \
  -Dtest=ThreeDAsyncTaskLiveIT -Dthreed.live=gitee
```

测试输出运行编号，并在 `demos/three-d-async-task-demo/target/3d-live/<平台>/<运行编号>/` 保存数据库和框架任务 ID。成功后会下载 GLB 或从 ZIP 提取 GLB，校验文件标识、版本、长度及网格，再保存为 `<平台>.glb`。

若已受理的任务在轮询中断开，或需要重新下载仍有效的资产，保留原平台参数并追加日志中的运行编号。下面的 `run-123` 需要替换为实际编号。

```bash
mvn -pl :three-d-async-task-demo -am test \
  -Dsurefire.failIfNoSpecifiedTests=false \
  -Dtest=ThreeDAsyncTaskLiveIT -Dthreed.live=gitee -Dthreed.resume=run-123
```

恢复模式只读取指定任务并继续到期查询或下载，不能重新提交失败任务，也不能续期已失效的链接。清理示例的 `target` 目录会删除数据库和模型文件，请先转存需要保留的内容。
