# 腾讯 TokenHub HY-3D

`agents-flex-3d-tencent-tokenhub` 接入腾讯 TokenHub 的 HY-3D 异步生成 API。它与腾讯云旧版混元生 3D 专项接口使用不同的鉴权和请求协议。`TENCENT_SECRET_ID`、`TENCENT_SECRET_KEY` 等腾讯云 API 密钥不能直接作为 TokenHub Bearer Token。

## Maven 依赖

```xml
<dependency>
    <groupId>com.agentsflex</groupId>
    <artifactId>agents-flex-3d-tencent-tokenhub</artifactId>
    <version>${agents-flex.version}</version>
</dependency>
```

## 初始化与调用

```java
TencentTokenHubThreeDModelConfig config = new TencentTokenHubThreeDModelConfig();
config.setApiKey(System.getenv("TENCENT_TOKEN_HUB_API_KEY"));
TencentTokenHubThreeDModel model = new TencentTokenHubThreeDModel(config);

GenerateThreeDRequest request = new GenerateThreeDRequest();
request.setPrompt("a simple ceramic cup");
request.addTargetFormat("GLB");
ThreeDResponse result = model.generateAndWait(request);
```

图生任务使用 `setReferenceImage(Image.ofUrl(...))`。默认模型为 `hy-3d-3.6`，也可通过 `setModel(...)` 选用 `hy-3d-3.6-flash`。结果格式每个任务只指定一种。多视图图生需要同时提供 `referenceImages` 和 `options.viewTypes`，后者是与图片顺序对应的字符串列表。

## 凭据和测试

真实测试优先读取环境变量 `TENCENT_TOKEN_HUB_API_KEY`，兼容旧名 `TENCENT_TOKENHUB_API_KEY`。请将仓库本地 `.env` 中对应的变量导入测试进程。未设置凭据时，JUnit 跳过真实测试。

以下命令会创建一个可能计费的纯几何任务，等到成功后下载 GLB 并校验文件头、版本和长度。追加 `-Dtokenhub.taskId=已有任务编号` 可复用同类型的有效任务，避免重复生成。

```bash
mvn -pl agents-flex-3d/agents-flex-3d-tencent-tokenhub -am test \
  '-Dtest=TencentTokenHubThreeDModel*Test' -Dsurefire.failIfNoSpecifiedTests=false
```

实测查询响应可能只包含本次调用的 `request_id`。适配器保留原任务编号用于下一轮查询。需要自行管理轮询时，可用 `generate(request)` 提交，保存 `getTaskId()`，再调用 `getResult(taskId)`。
