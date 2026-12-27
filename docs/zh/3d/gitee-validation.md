# Gitee AI 模力方舟图生 3D

`agents-flex-3d-gitee` 通过模力方舟的托管 API 从一张参考图生成 3D 资产。使用 Gitee AI 的 API Key 即可提交和查询任务，无需自行部署模型引擎。

## 选择模型

| 模型标识 | Java 常量（`GiteeThreeDModels`） | 输出 | 专属参数 |
| --- | --- | --- | --- |
| Hunyuan3D-2 | `HUNYUAN_3D_2` | GLB | `setTexture`，以及 `num_inference_steps`、`octree_resolution`、`guidance_scale` |
| Hi3DGen | `HI_3D_GEN` | GLB 或 STL | 用 `addTargetFormat("STL")` 选择 STL，默认 GLB |
| Idol | `IDOL` | PLY 高斯泼溅 | `mode`、`steps`、`num_gaussians`、`cfg_strength`、`rescale_t`、`crop_margin` |

默认使用 Hunyuan3D-2，纹理默认开启。三个模型均使用 `setSeed` 指定随机种子。扩展参数通过 `addOption` 设置，仅传递上表对应模型的标量选项。每次只能选择一种输出格式。接口仅接受单张图片，不支持纯文本、多视图、提示词、PBR 或面数设置。

## Maven 依赖

```xml
<dependency>
    <groupId>com.agentsflex</groupId>
    <artifactId>agents-flex-3d-gitee</artifactId>
    <version>${agents-flex.version}</version>
</dependency>
```

## 从图片生成网格

[快速开始](./getting-started) 介绍如何用默认的 Hunyuan3D-2 生成 GLB 并在网页中预览。以下示例使用 Hi3DGen 生成 STL。

```java
import com.agentsflex.core.model.image.Image;
import com.agentsflex.core.model.threed.GenerateThreeDRequest;
import com.agentsflex.core.model.threed.ThreeDAsset;
import com.agentsflex.core.model.threed.ThreeDResponse;
import com.agentsflex.core.model.threed.ThreeDTaskStatus;
import com.agentsflex.threed.gitee.GiteeThreeDModel;
import com.agentsflex.threed.gitee.GiteeThreeDModelConfig;
import com.agentsflex.threed.gitee.GiteeThreeDModels;
import java.io.File;

GiteeThreeDModelConfig config = new GiteeThreeDModelConfig();
config.setApiKey(System.getenv("GITEE_APIKEY"));
GiteeThreeDModel model = new GiteeThreeDModel(config);

GenerateThreeDRequest request = new GenerateThreeDRequest();
request.setModel(GiteeThreeDModels.HI_3D_GEN);
request.setReferenceImage(Image.ofUrl(
    "https://asset.ark-doc-resources.cn/images/domain-models/seed3d_imageTo3d.png"));
request.addTargetFormat("STL");
request.setSeed(1234);

ThreeDResponse result = model.generateAndWait(request);
if (result != null && result.getStatus() == ThreeDTaskStatus.SUCCEEDED) {
    for (ThreeDAsset asset : result.getAssets()) {
        if ("stl".equalsIgnoreCase(asset.getFormat())) {
            asset.writeToFile(new File("output/model.stl"));
            break;
        }
    }
}
```

也可以传入 `Image.ofBytes(bytes, "image/png")` 或通过 `Image.setB64Json` 设置纯 Base64。使用 URL 时，客户端会先下载图片，请只传入可信的图片地址。平台密钥只用于提交和查询。

## 异步调用

- `generate(request)` 将图片作为 multipart 表单的 `image` 文件上传到 `POST https://api.moark.com/v1/async/image-to-3d`。保存响应中的 `taskId`，便于稍后查询。
- `getResult(taskId)` 调用 `GET https://api.moark.com/v1/task/{taskId}`。实测 `waiting` 表示排队，`in_progress` 表示运行中，此时起止时间可能为空。成功后从 `output.file_url` 提取资产，请及时下载。
- `generateAndWait` 默认每 10 秒查询一次，最多等待 30 分钟。本地超时后可用原任务编号继续查询，重新提交可能重复计费。
- 格式依据实际文件路径判断。Hi3DGen 的表单始终传 `type=glb`，用 `file_format` 区分 GLB 与 STL。Idol 的表单同样按照平台示例传 `type=glb`。

## 验证

已使用真实凭据完成 Hunyuan3D-2 的带纹理及无纹理 GLB、Hi3DGen 的 GLB 及 STL 下载。GLB 校验版本、文件长度、网格和纹理声明，二进制 STL 校验三角面数与文件长度的一致性。

Idol 已验证提交和排队查询。2026-12-26 的真实任务在 30 分钟内未开始执行，PLY 下载和文件内容尚未完成验收。可通过下表的任务号参数复查已有任务。

默认构建只执行离线测试。运行真实生成前，将本地 `.env` 中的 `GITEE_APIKEY` 导入测试进程，并显式开启真实调用。以下命令将生成五份资产，可能产生费用。

```bash
mvn -pl agents-flex-3d/agents-flex-3d-gitee -am test \
  '-Dtest=GiteeThreeDModel*Test' -Dsurefire.failIfNoSpecifiedTests=false -Dgitee.live=true
```

通过 `-Dtest=GiteeThreeDModelIntegrationTest#verifiesHi3DGenStl` 可单独验证指定用例。向命令追加对应的任务号参数可只查询和下载已有任务，其他未指定任务号的用例仍会提交新任务。

| 验收场景 | 测试方法 | 复用任务的参数名 |
| --- | --- | --- |
| 混元无纹理 GLB | `verifiesHunyuan` | `-Dgitee.task.Hunyuan3D-2.glb` |
| 混元默认纹理 GLB | `verifiesHunyuanTexture` | `-Dgitee.task.Hunyuan3D-2.texture.glb` |
| Hi3DGen 网格 | `verifiesHi3DGenGlb` | `-Dgitee.task.Hi3DGen.glb` |
| Hi3DGen 二进制 STL | `verifiesHi3DGenStl` | `-Dgitee.task.Hi3DGen.stl` |
| Idol 高斯泼溅 | `verifiesIdol` | `-Dgitee.task.Idol.ply` |

模型和参数参考 [3D 大模型文档](https://www.moark.com/docs/products/apis/3d/)、[Hunyuan3D-2](https://moark.com/serverless-api?model=Hunyuan3D-2)、[Hi3DGen](https://moark.com/serverless-api?model=Hi3DGen) 和 [Idol](https://moark.com/serverless-api?model=Idol) 各自的 API 示例。
