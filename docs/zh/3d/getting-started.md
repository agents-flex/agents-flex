# 3D 模型生成快速开始

本文以阿里云百炼 Tripo 为例，介绍文生、单图和多图生成。直接使用 Tripo 官方密钥时请参考 [Tripo 官方适配器](tripo.md)。其他适配器见 [模力方舟 Gitee AI](gitee-validation.md)、[腾讯 TokenHub](tencent-tokenhub.md)、[火山方舟](volcengine.md) 和 [Meshy](meshy.md)。接口返回临时模型地址，建议任务成功后及时下载保存。百炼生成 API 当前文档说明模型链接有效期为 2 小时，任务 ID 有效期为 24 小时。

需要在后台排队、重试查询或重启后继续跟踪生成任务时，请参考 [3D 模型异步任务](../async-task/three-d)。

## Maven

```xml
<dependency>
    <groupId>com.agentsflex</groupId>
    <artifactId>agents-flex-3d-aliyun</artifactId>
    <version>${agents-flex.version}</version>
</dependency>
```

## 文生 3D

```java
import com.agentsflex.core.model.threed.GenerateThreeDRequest;
import com.agentsflex.core.model.threed.ThreeDResponse;
import com.agentsflex.threed.aliyun.AliyunThreeDModel;
import com.agentsflex.threed.aliyun.AliyunThreeDModelConfig;
import com.agentsflex.threed.aliyun.AliyunThreeDModels;

AliyunThreeDModelConfig config = new AliyunThreeDModelConfig();
config.setApiKey(System.getenv("DASHSCOPE_API_KEY"));
config.setWorkspaceId(System.getenv("DASHSCOPE_WORKSPACE_ID"));
config.setModel(AliyunThreeDModels.TRIPO_P1_0);
AliyunThreeDModel model = new AliyunThreeDModel(config);

GenerateThreeDRequest request = new GenerateThreeDRequest();
request.setPrompt("一只可爱的猫，干净的拓扑，单体模型");
request.setTexture(true);
ThreeDResponse response = model.generateAndWait(request);
if (response.getStatus().name().equals("SUCCEEDED") && !response.getAssets().isEmpty()) {
    response.getAssets().get(0).writeToFile(new java.io.File("output/cat.glb"));
}
```

`generate()` 只提交任务，之后用 `getResult(taskId)` 轮询；`generateAndWait()` 使用配置中的默认超时和轮询间隔。请求也可以用 `setReferenceImage(Image.ofUrl(...))` 进行单图生成，或调用 `addReferenceImage(...)` 提供多图。多图按前、左、后、右顺序排列，至少 2 张，最多 4 张，前视图必填。

百炼 API 需要 DashScope API Key 和业务空间 ID。配置中的 endpoint 会由 `workspaceId` 设置为北京地域地址。非北京地域使用前应按百炼当前文档调整 endpoint。使用 FBX 目标格式时需选用 Tripo-H3.1。P1.0 输出 GLB。

## 测试

```bash
mvn -pl agents-flex-core,agents-flex-3d/agents-flex-3d-aliyun -am test
```

真实 API 集成验证需提供 `DASHSCOPE_API_KEY` 和 `DASHSCOPE_WORKSPACE_ID`。真实生成会消耗平台额度。
