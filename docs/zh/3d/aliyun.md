# 阿里云百炼 Tripo 3D 资源生成

`agents-flex-3d-aliyun` 通过百炼业务空间调用 Tripo，支持文生、单图和多视图生成。使用 Tripo 开发者平台签发的密钥时，请改用 [Tripo 官方适配器](./tripo)。

## 添加依赖

```xml
<dependency>
    <groupId>com.agentsflex</groupId>
    <artifactId>agents-flex-3d-aliyun</artifactId>
    <version>${agents-flex.version}</version>
</dependency>
```

## 配置业务空间

在运行环境中设置 `DASHSCOPE_API_KEY` 和 `DASHSCOPE_WORKSPACE_ID`，并确认对应业务空间已开通所选模型。`setWorkspaceId(...)` 会设置北京地域的服务地址。需要覆盖地址时，先设置业务空间，再调用 `setEndpoint(...)`。

```java
import com.agentsflex.core.model.image.Image;
import com.agentsflex.core.model.threed.GenerateThreeDRequest;
import com.agentsflex.core.model.threed.ThreeDAsset;
import com.agentsflex.core.model.threed.ThreeDResponse;
import com.agentsflex.core.model.threed.ThreeDTaskStatus;
import com.agentsflex.threed.aliyun.AliyunThreeDModel;
import com.agentsflex.threed.aliyun.AliyunThreeDModelConfig;
import com.agentsflex.threed.aliyun.AliyunThreeDModels;
import java.io.File;

AliyunThreeDModelConfig config = new AliyunThreeDModelConfig();
config.setApiKey(System.getenv("DASHSCOPE_API_KEY"));
config.setWorkspaceId(System.getenv("DASHSCOPE_WORKSPACE_ID"));
config.setModel(AliyunThreeDModels.TRIPO_P1_0);
AliyunThreeDModel model = new AliyunThreeDModel(config);
```

| `AliyunThreeDModels` 常量 | 模型标识 | 目标格式 |
| --- | --- | --- |
| `TRIPO_P1_0` | `Tripo/Tripo-P1.0` | GLB，适配器默认模型 |
| `TRIPO_H3_1` | `Tripo/Tripo-H3.1` | GLB 或 FBX |

## 构造生成请求

以下三段代码任选一段，与上面的配置和下方的提交代码组合使用。每个任务只指定一种目标格式。

### 文生 3D

```java
GenerateThreeDRequest request = new GenerateThreeDRequest();
request.setPrompt("一艘木制玩具帆船，单桅，白色三角帆，船体轮廓清晰");
request.setTexture(true);
request.addTargetFormat("GLB");
```

### 单图生成

```java
GenerateThreeDRequest request = new GenerateThreeDRequest();
request.setReferenceImage(Image.ofUrl("https://example.com/boat/front.png"));
request.addTargetFormat("GLB");
```

### 多视图生成

将示例地址替换为服务商可访问的图片。按前、左、后、右的顺序提供同一物体的 2 至 4 张图片，第一张使用正面图。建议全部使用 `addReferenceImage(...)`。如使用 JPEG，请设置对应的 MIME 类型，适配器会据此填写图片类型。

```java
GenerateThreeDRequest request = new GenerateThreeDRequest();
request.addReferenceImage(Image.ofUrl("https://example.com/boat/front.png"));
request.addReferenceImage(Image.ofUrl("https://example.com/boat/left.png"));
request.addReferenceImage(Image.ofUrl("https://example.com/boat/back.png"));
request.setModel(AliyunThreeDModels.TRIPO_H3_1);
request.addTargetFormat("FBX");
```

## 提交和保存

默认每 15 秒查询一次，最多等待 10 分钟。示例根据实际返回的资产格式选择文件扩展名。

```java
ThreeDResponse result = model.generateAndWait(request);
if (result == null) {
    throw new IllegalStateException("未收到百炼响应，请核查任务记录");
}
if (result.getStatus() == ThreeDTaskStatus.TIMED_OUT) {
    System.out.println("稍后使用原任务编号查询 " + result.getTaskId());
    return;
}
if (result.getStatus() != ThreeDTaskStatus.SUCCEEDED) {
    throw new IllegalStateException("百炼任务未成功，错误码 " + result.getErrorCode());
}
for (ThreeDAsset asset : result.getAssets()) {
    if ("glb".equalsIgnoreCase(asset.getFormat())) {
        asset.writeToFile(new File("output/boat.glb"));
        return;
    }
    if ("fbx".equalsIgnoreCase(asset.getFormat())) {
        asset.writeToFile(new File("output/boat.fbx"));
        return;
    }
}
throw new IllegalStateException("没有可下载的 GLB 或 FBX 文件");
```

服务端也可采用 [分开提交和查询](./3d-generation) 的方式。百炼返回的任务编号来自 `output.task_id`。如果提交已受理但查询提示产品未开通，请检查业务空间、模型权限和地域，再决定是否需要新建任务。

## 参数映射

| Java 请求 | 百炼请求字段 |
| --- | --- |
| `setPrompt` | `input.prompt` |
| `setReferenceImage` | 单图模式下的 `input.image` |
| `addReferenceImage` | 多视图模式下的 `input.images` |
| `setTexture`、`setPbr` | `parameters.texture`、`parameters.pbr` |
| `setNegativePrompt` | `parameters.negative_prompt` |
| `setSeed`、`setPolygonCount` | `parameters.model_seed`、`parameters.face_limit` |
| `addTargetFormat` | FBX 对应 `parameters.quad=true`，GLB 对应 `false` |

同一条结果含有多个下载地址时，适配器依次优先选择 `pbr_model_url`、`base_model_url` 和 `model_url`。若有预览图，可用 `asset.getThumbnailUrl()` 获取。请在临时地址失效前转存文件。

## 验证

在仓库根目录运行离线参数映射测试，无需密钥。

```bash
mvn -pl :agents-flex-3d-aliyun -am test \
  -Dtest=AliyunThreeDModelTest -Dsurefire.failIfNoSpecifiedTests=false
```

需要验证真实提交、轮询和下载时，请参考 [真实验收示例](../async-task/three-d)，使用 `-Dthreed.live=aliyun`。新建任务可能产生费用。
