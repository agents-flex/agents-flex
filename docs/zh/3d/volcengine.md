# 火山方舟 Seed3D

`agents-flex-3d-volcengine` 适配火山方舟 Doubao Seed3D 异步图生 3D API。当前模型通过单张图生成 3D 文件。它的 `content[].type=text` 只接受 `--subdivisionlevel` 与 `--fileformat` 参数命令，不能用自然语言文本生成模型。因此该 provider 会拒绝纯文生、多图和不支持的选项。

## Maven 依赖

```xml
<dependency>
    <groupId>com.agentsflex</groupId>
    <artifactId>agents-flex-3d-volcengine</artifactId>
    <version>${agents-flex.version}</version>
</dependency>
```

## 图生 3D

```java
import com.agentsflex.core.model.image.Image;
import com.agentsflex.core.model.threed.GenerateThreeDRequest;
import com.agentsflex.core.model.threed.ThreeDAsset;
import com.agentsflex.core.model.threed.ThreeDResponse;
import com.agentsflex.core.model.threed.ThreeDTaskStatus;
import com.agentsflex.threed.volcengine.VolcengineThreeDModel;
import com.agentsflex.threed.volcengine.VolcengineThreeDModelConfig;

VolcengineThreeDModelConfig config = new VolcengineThreeDModelConfig();
config.setApiKey(System.getenv("ARK_API_KEY"));
VolcengineThreeDModel model = new VolcengineThreeDModel(config);

GenerateThreeDRequest request = new GenerateThreeDRequest();
request.setReferenceImage(Image.ofUrl("https://asset.ark-doc-resources.cn/images/domain-models/seed3d_imageTo3d.png"));
request.addTargetFormat("GLB");
request.addOption("subdivisionlevel", "medium");
ThreeDResponse response = model.generateAndWait(request);
if (response != null && response.getStatus() == ThreeDTaskStatus.SUCCEEDED) {
    for (ThreeDAsset asset : response.getAssets()) {
        if ("zip".equalsIgnoreCase(asset.getFormat())) {
            asset.writeToFile(new java.io.File("output/seed3d.zip"));
            break;
        }
    }
}
```

## 参数和下载

适配器默认使用 `VolcengineThreeDModels.DOUBAO_SEED3D_2_0_260328`，每 5 秒查询一次，最多等待 10 分钟。需要单独调度时，用 `generate(request)` 提交一次，再用 `getResult(taskId)` 查询原任务。

- `subdivisionlevel` 可选 `low`、`medium` 或 `high`。适配器会将该选项和目标格式转换为参数命令。
- `texture`、`pbr`、`polygonCount`、`seed` 和 `negativePrompt` 需留空。
- 即使指定 GLB，`ThreeDAsset.getFormat()` 返回的也是 `zip`。请及时下载压缩包，解压后将其中的 GLB 导入 [Three.js 查看器](./getting-started)。

当前支持 `GLB`、`OBJ`、`USD`、`USDZ`。输入图片可用公网 URL、Base64 Data URI 或 `Image` 的字节表示。火山方舟对图片尺寸、宽高比及请求体大小有限制，调用时应以官方文档为准。

## 测试

```bash
mvn -pl agents-flex-core,agents-flex-3d/agents-flex-3d-volcengine -am test
```

真实集成测试会读取 `ARK_API_KEY`（或 `VOLC_API_KEY`）并提交一笔计费任务。参见[创建 3D 生成任务 API](https://docs.volcengine.com/docs/ark/create-3d-generation-task-api?lang=zh)和[查询 3D 生成任务 API](https://docs.volcengine.com/docs/ark/get-3d-generation-task-api?lang=zh)。
