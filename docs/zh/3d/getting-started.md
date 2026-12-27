# 3D 资源生成快速开始

用一张参考图生成 3D 网格，保存为 `output/model.glb`，再用 Three.js 在浏览器中查看。示例使用 Gitee AI 模力方舟的 Hunyuan3D-2。只有文字描述时，可以直接看 [腾讯 TokenHub 文生 3D](./tencent-tokenhub) 或 [阿里云百炼 Tripo](./aliyun)。

## 第一步　准备依赖和密钥

在 Java 项目的 `pom.xml` 中加入以下依赖，将 `agents-flex.version` 设为项目使用的 Agents-Flex 版本。该模块会传递引入 `agents-flex-core`。

```xml
<dependency>
    <groupId>com.agentsflex</groupId>
    <artifactId>agents-flex-3d-gitee</artifactId>
    <version>${agents-flex.version}</version>
</dependency>
```

在启动 Java 程序的环境中设置 `GITEE_APIKEY`。IDE 运行时，可在运行配置的环境变量中填写。下面使用占位符，请勿将实际密钥提交到仓库。

```bash
export GITEE_APIKEY="your-api-key"
```

## 第二步　生成并保存 GLB

将下面的类保存为 `ThreeDQuickStart.java`，通过 IDE 运行 `main`。不传参数时会提交一笔可能计费的图生 3D 任务。程序使用公开样例图，替换为自己的图片时，请提供可信且 Java 客户端可访问的地址。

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

/** 从一张参考图生成 GLB，也可传入已有任务编号查询一次。 */
public class ThreeDQuickStart {
    /** 无参数时提交并等待，传入任务编号时只查询原任务。 */
    public static void main(String[] args) {
        String key = System.getenv("GITEE_APIKEY");
        if (key == null || key.trim().isEmpty()) {
            throw new IllegalStateException("请配置 GITEE_APIKEY");
        }

        GiteeThreeDModelConfig config = new GiteeThreeDModelConfig();
        config.setApiKey(key);
        config.setModel(GiteeThreeDModels.HUNYUAN_3D_2);
        config.setTimeoutMillis(30 * 60_000L);
        config.setPollIntervalMillis(10_000L);
        GiteeThreeDModel model = new GiteeThreeDModel(config);

        ThreeDResponse result;
        if (args.length == 0) {
            GenerateThreeDRequest request = new GenerateThreeDRequest();
            request.setReferenceImage(Image.ofUrl(
                "https://asset.ark-doc-resources.cn/images/domain-models/seed3d_imageTo3d.png"));
            request.setTexture(false);
            request.addTargetFormat("GLB");
            result = model.generateAndWait(request);
        } else {
            // 复查原任务，避免重复生成和计费。
            result = model.getResult(args[0]);
        }

        if (result == null) {
            throw new IllegalStateException("未收到响应，请核查平台任务记录");
        }
        System.out.println("任务编号 " + result.getTaskId() + "，状态 " + result.getStatus());
        if (result.getStatus() == ThreeDTaskStatus.TIMED_OUT || !result.isTerminal()) {
            System.out.println("稍后请将原任务编号作为程序参数再次查询");
            return;
        }
        if (result.getStatus() != ThreeDTaskStatus.SUCCEEDED) {
            throw new IllegalStateException("生成未成功，错误码 " + result.getErrorCode());
        }

        // 按文件格式查找目标模型，避免依赖结果顺序。
        for (ThreeDAsset asset : result.getAssets()) {
            if ("glb".equalsIgnoreCase(asset.getFormat())) {
                File file = new File("output/model.glb");
                asset.writeToFile(file);
                System.out.println("模型已保存到 " + file.getAbsolutePath());
                return;
            }
        }
        throw new IllegalStateException("任务已完成，但没有返回 GLB 文件");
    }
}
```

示例关闭纹理，方便先检查几何形状。需要带贴图的模型时，在首次提交前改为 `request.setTexture(true)`。需要 STL 时，请改用 [Hi3DGen 示例](./gitee-validation)。

程序每 10 秒查询一次，最多等待 30 分钟。如果输出 `TIMED_OUT`，将原任务编号填入 IDE 的程序参数再运行。带编号的分支只查询一次，若仍在排队或生成中，可稍后继续查询。

## 第三步　在网页中预览

已下载的 GLB 可以直接导入仓库中的 `demos/threejs-demo`。查看器自带一份带纹理的示例模型，无需密钥即可试用。

在 Agents-Flex 仓库根目录打开终端，使用示例所需的 Node.js 20.19+ 或 22.12+ 环境执行以下命令。

```bash
cd demos/threejs-demo
npm ci
npm run dev
```

1. 打开终端输出的本地地址，使用支持 WebGL 2 的浏览器。
2. 单击「导入模型」或直接拖入 `output/model.glb`。
3. 按住鼠标左键旋转，滚轮缩放，切换白模或线框检查网格。

查看器支持内嵌资源的普通 GLB 和 STL。火山方舟交付的 ZIP 要先解压。临时导入的模型刷新后会消失，需要长期展示时，可将文件放入 `demos/threejs-demo/public/models/` 并在示例目录运行 `npm run models`。发布前请检查该目录中的模型是否允许公开。

## Web 服务如何接入

`generateAndWait` 会占用当前线程。服务端可改用 `generate(request)` 提交一次，保存返回的 `taskId`，随后定时调用 `getResult(taskId)`。这两种方式任选其一。

如果要在重启后继续查询，使用 [ThreeDAsyncTaskHandler](../async-task/three-d) 将请求交给后台 Worker。业务端保存 `AsyncTask.id`，Worker 负责管理服务商任务编号。

## 常见问题

### 为什么有任务编号却没有文件？

任务编号通常只表示服务商已受理。等到 `SUCCEEDED` 后再检查 `getAssets()`。文件格式取决于所选模型，下载 URL 也可能有时效。

### 为什么生成的模型没有颜色？

示例显式关闭了纹理。生成带贴图的 GLB 后，在查看器中选择材质显示模式。STL 主要用于几何网格，不能用它验证 GLB 的贴图效果。

### 如何切换到文本或多视图输入？

先选择[支持相应输入的适配器](./3d-generation)，再替换 Maven 依赖、配置和模型类。文生任务用 `setPrompt(...)`，多视图用 `addReferenceImage(...)`。例如 [Tripo 官方](./tripo) 按位置区分视角，[腾讯 TokenHub](./tencent-tokenhub) 则需要额外提供 `viewTypes`。
