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
config.setApiKey(System.getenv("TENCENT_TOKENHUB_API_KEY"));
TencentTokenHubThreeDModel model = new TencentTokenHubThreeDModel(config);

GenerateThreeDRequest request = new GenerateThreeDRequest();
request.setPrompt("a simple ceramic cup");
request.addTargetFormat("GLB");
ThreeDResponse submitted = model.generate(request);
ThreeDResponse result = model.getResult(submitted.getTaskId());
```

图生任务使用 `setReferenceImage(Image.ofUrl(...))`。默认模型为 `hy-3d-3.6`，也可通过 `setModel(...)` 选用 `hy-3d-3.6-flash`。结果格式每个任务只指定一种。多视图图生需要同时提供 `referenceImages` 和 `options.viewTypes`，后者是与图片顺序对应的字符串列表。

## 凭据和测试

真实调用测试读取 `TENCENT_TOKENHUB_API_KEY`。现有 `.env` 中的腾讯云密钥属于其他鉴权体系，因此不会被误用为 TokenHub 凭据。

```bash
TENCENT_TOKENHUB_API_KEY=... mvn -pl agents-flex-core,agents-flex-3d/agents-flex-3d-tencent-tokenhub -am test
```
