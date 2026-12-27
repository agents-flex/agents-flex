# Tripo 官方 3D 生成

`agents-flex-3d-tripo` 直连 Tripo 官方 v3 API，支持文生、单图和多视图生成、任务查询及模型下载。使用 Tripo 开发者平台签发的 API Key。持有 DashScope 密钥和百炼业务空间 ID 时，请参考[阿里云百炼接入示例](./aliyun)。

## Maven 依赖

```xml
<dependency>
    <groupId>com.agentsflex</groupId>
    <artifactId>agents-flex-3d-tripo</artifactId>
    <version>${agents-flex.version}</version>
</dependency>
```

## 文生 3D

```java
import com.agentsflex.core.model.image.Image;
import com.agentsflex.core.model.threed.GenerateThreeDRequest;
import com.agentsflex.core.model.threed.ThreeDAsset;
import com.agentsflex.core.model.threed.ThreeDResponse;
import com.agentsflex.core.model.threed.ThreeDTaskStatus;
import com.agentsflex.threed.tripo.TripoThreeDModel;
import com.agentsflex.threed.tripo.TripoThreeDModelConfig;
import com.agentsflex.threed.tripo.TripoThreeDModels;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Paths;

TripoThreeDModelConfig config = new TripoThreeDModelConfig();
config.setApiKey(System.getenv("TRIPO_API_KEY"));
TripoThreeDModel model = new TripoThreeDModel(config);

GenerateThreeDRequest request = new GenerateThreeDRequest();
request.setPrompt("A blue ceramic mug with a round handle");
request.setTexture(false);
request.addTargetFormat("GLB");
ThreeDResponse result = model.generateAndWait(request);
if (result != null && result.getStatus() == ThreeDTaskStatus.SUCCEEDED) {
    for (ThreeDAsset asset : result.getAssets()) {
        if ("glb".equalsIgnoreCase(asset.getFormat())) {
            asset.writeToFile(new File("output/mug.glb"));
            break;
        }
    }
}
```

`generateAndWait` 默认每 5 秒查询一次，最多等待 10 分钟。也可用 `generate(request)` 提交后保存 `getTaskId()`，再调用 `model.getResult(taskId)`。本地超时不会取消服务端任务，建议用原编号复查，避免重复计费。

## 单图与多视图

以下示例复用上面的 `model`。单图支持公网 HTTP(S) URL、`Image.ofBytes` 和 `Image.setB64Json` 设置的纯 Base64。公网 URL 由 Tripo 读取。本地图片需为不超过 20 MB 的 JPEG 或 PNG，客户端会在系统临时目录中创建带后缀的文件，上传完成后清理。

```java
GenerateThreeDRequest single = new GenerateThreeDRequest();
single.setReferenceImage(Image.ofBytes(Files.readAllBytes(Paths.get("front.png")), "image/png"));
single.setModel(TripoThreeDModels.P2);
single.setPolygonCount(8000);
ThreeDResponse singleTask = model.generate(single);
```

多视图按**前、左、后、右**排列，正面必填。使用 2 至 4 张有效图片，缺失的中间视角用 `null` 占位，末尾缺失的视角可以省略。若同时提供单图字段和列表，单图字段排在最前面。适配器会把位置转换为方向键，仅发送有图片的视角。

```java
GenerateThreeDRequest views = new GenerateThreeDRequest();
views.addReferenceImage(Image.ofBytes(Files.readAllBytes(Paths.get("front.png")), "image/png"));
views.addReferenceImage(null); // 没有左视图，下一张是背面
views.addReferenceImage(Image.ofBytes(Files.readAllBytes(Paths.get("back.png")), "image/png"));
ThreeDResponse multiTask = model.generate(views);
```

## 版本与参数

| 版本常量 | 官方版本号 | 选择建议 |
| --- | --- | --- |
| `H3_5` | `v3.5-20261108` | 默认版本，支持 `upscale`，不支持 `quad` 和 `smart_low_poly` |
| `H3_1` | `v3.1-20260211` | 需要四边面网格或智能低多边形生成时可选 |
| `H3_0` | `v3.0-20250812` | 兼容既有 H3.0 请求 |
| `P1` | `P1-20260311` | 三角面网格，可指定 50 至 20,000 面 |
| `P2` | `P2-20260801` | 三角面上限 50,000，四边面上限 25,000 |

- 使用 `config.setModel(...)` 修改默认版本，或用 `request.setModel(...)` 覆盖单次请求。
- `setTexture(false)` 会同时关闭 PBR。显式指定关闭纹理但开启 PBR 时，适配器在本地返回参数错误。
- `setPolygonCount` 映射为 `face_limit`，`setSeed` 映射为 `model_seed`。可使用 `addOption` 设置 `texture_seed`、`geometry_quality`、`texture_quality` 等参数。不同版本支持的选项以对应模型文档为准。
- 文生任务支持最长 1024 个字符的正向提示词和最长 255 个字符的负向提示词。图片生成请求请勿附带文本提示词。
- 普通生成使用 GLB。H3.1 等支持四边面输出的版本可设置 `addOption("quad", true)` 并指定 FBX。适配器不额外发起格式转换任务，实际格式根据模型链接路径解析。
- 查询成功后从 `data.output.model_url` 获取资产，`rendered_image_url` 对应预览图。请在临时链接失效前下载。原始响应保存在 `provider.response` 元数据中，其中可能含有签名地址。

## 验收

在仓库根目录运行以下命令。单元测试检查任务和参数映射，本地 HTTP 测试验证 multipart 上传、令牌传递、连续查询、下载与鉴权隔离，均不需要真实凭据。

```bash
mvn -pl agents-flex-3d/agents-flex-3d-tripo -am test \
  '-Dtest=TripoThreeDModel*Test' -Dsurefire.failIfNoSpecifiedTests=false
```

真实验收需要将 `TRIPO_API_KEY` 导入进程环境。以下命令会提交一次可能计费的文生任务，下载并校验 GLB 结构和网格。追加 `-Dtripo.taskId=已有任务编号` 可复用尚未过期的 GLB 任务。

```bash
mvn -pl agents-flex-3d/agents-flex-3d-tripo -am test \
  -Dtest=TripoThreeDModelLiveIT -Dtripo.live=true -Dsurefire.failIfNoSpecifiedTests=false
```

## 官方资料

- [文生模型](https://developers.tripo3d.ai/en/docs/generation-text-to-model/standard)
- [单图生成](https://developers.tripo3d.ai/en/docs/generation-image-to-model/standard)
- [多视图生成](https://developers.tripo3d.ai/en/docs/generation-multiview-to-model/standard)
- [P 系列参数](https://developers.tripo3d.ai/en/docs/generation-image-to-model/p)
- [文件上传](https://developers.tripo3d.ai/en/docs/files)
- [任务查询](https://developers.tripo3d.ai/en/docs/task-query)
