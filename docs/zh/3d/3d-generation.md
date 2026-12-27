# 3D 资源生成

Agents-Flex 的 `agents-flex-3d` 模块提供统一的 Java 接口，可从文字、单张图片或同一物体的多个视角生成 3D 模型。生成成功后，通过 `ThreeDResponse.getAssets()` 取得模型文件、格式和可选的预览图。

第一次使用可以跟着 [快速开始](./getting-started) 生成一份 GLB，再用仓库里的 Three.js 示例旋转、缩放并检查网格。需要在应用重启后继续查询时，请使用 [3D 模型异步任务](../async-task/three-d)。

## 选择服务商

下表列出本仓库适配器实现的能力。点击服务商名称查看 Maven 依赖、凭据和具体参数。生成前还需确认账号有权使用所选模型。

| 服务商 | 文本 | 单图 | 多视图 | 输出与限制 |
| --- | :---: | :---: | :---: | --- |
| [阿里云百炼 Tripo](./aliyun) | 支持 | 支持 | 支持 | 默认 GLB，H3.1 可指定 FBX |
| [火山方舟 Seed3D](./volcengine) | — | 支持 | — | ZIP 包含指定的 GLB、OBJ、USD 或 USDZ |
| [Gitee AI 模力方舟](./gitee-validation) | — | 支持 | — | Hunyuan3D-2 输出 GLB，Hi3DGen 输出 GLB 或 STL，Idol 输出 PLY |
| [腾讯 TokenHub](./tencent-tokenhub) | 支持 | 支持 | 支持 | 每次选一种目标格式，多视图需传 `viewTypes` |
| [Tripo 官方](./tripo) | 支持 | 支持 | 支持 | 普通网格用 GLB，支持四边面的版本可配置 FBX |
| [Meshy](./meshy) | 支持 | 支持 | — | 可请求多种格式，例如 GLB 和 OBJ |

例如，只有一张商品照片且需要 STL 时，可选 Gitee AI 的 Hi3DGen。持有 Tripo 官方密钥时使用 `agents-flex-3d-tripo`，通过百炼调用 Tripo 则使用 `agents-flex-3d-aliyun`。两者的凭据、模型标识和任务编号分别管理。

## 模块组成

应用只需引入所选服务商的 Maven 模块。各适配器都依赖 `agents-flex-core`，通用类型位于 `com.agentsflex.core.model.threed`。

```text
agents-flex-3d
├── agents-flex-3d-aliyun
├── agents-flex-3d-volcengine
├── agents-flex-3d-gitee
├── agents-flex-3d-tencent-tokenhub
├── agents-flex-3d-tripo
└── agents-flex-3d-meshy
```

| 类型 | 职责 |
| --- | --- |
| `ThreeDModel` | 提交、单次查询和阻塞等待 |
| `BaseThreeDModel` | 根据输入推断生成方式，检查图片数量并读取默认配置 |
| `BaseThreeDConfig` | 配置默认模型、查询路径、轮询间隔和等待超时 |
| `GenerateThreeDRequest` | 描述本次输入、网格、材质及目标格式 |
| `ThreeDGenerationMode` | 区分文本、单图和多视图输入 |
| `ThreeDResponse` | 返回任务编号、状态、可选进度、资产列表、错误和元数据 |
| `ThreeDTaskStatus` | 统一各服务商的任务状态 |
| `ThreeDAsset` | 表示单个文件，提供下载和写入磁盘的方法 |

## 提交与查询

`ThreeDModel` 提供三个主要方法。选择其中一种提交方式即可。

| 方法 | 行为 |
| --- | --- |
| `generate(request)` | 提交一次新任务，返回受理结果或终态 |
| `getResult(taskId)` | 查询一次已有任务，不创建新任务 |
| `generateAndWait(request, timeoutMillis, pollIntervalMillis)` | 提交新任务，再按指定间隔阻塞查询，两个时间参数均为正数，单位为毫秒 |

### 后台查询

服务端可以在提交后保存服务商、模型配置标识和任务编号，后续由后台调度器查询。以下片段假设已按服务商文档创建 `model` 和 `request`。

```java
ThreeDResponse submitted = model.generate(request);
if (submitted == null || submitted.isError()) {
    throw new IllegalStateException(submitted == null
        ? "提交未收到响应" : "提交失败，错误码 " + submitted.getErrorCode());
}
if (submitted.isTerminal()) {
    // 直接返回终态时，按状态处理结果，无需安排查询。
    return submitted;
}
String taskId = submitted.getTaskId();
if (taskId == null || taskId.trim().isEmpty()) {
    throw new IllegalStateException("未收到任务编号，请先核查远端记录");
}
// 在此保存 taskId，后续由调度器触发查询。
return submitted;
```

每次调度只查询一次。请使用提交时保存的任务编号，单次 HTTP 请求的 `request_id` 不能用来跟踪生成任务。

```java
ThreeDResponse latest = model.getResult(taskId);
if (latest != null && latest.getStatus() == ThreeDTaskStatus.SUCCEEDED) {
    // 任务成功后，按文件格式选择需要转存的资产。
    for (ThreeDAsset asset : latest.getAssets()) {
        System.out.println(asset.getFormat());
    }
}
```

如果需要持久化、限流、失败退避和取消跟踪，可以将模型注册给 `ThreeDAsyncTaskHandler`。业务接口只调用 `manager.submit()`，后续由 Worker 负责提交到服务商和查询进度。

### 阻塞等待

命令行或离线脚本可以直接等待。以下示例最多轮询 10 分钟，每 5 秒查询一次。

```java
ThreeDResponse result = model.generateAndWait(request, 600_000L, 5_000L);
```

各服务商的具体模型类还提供 `generateAndWait(request)`，使用 Config 的默认值。可以用 `setTimeoutMillis(...)` 和 `setPollIntervalMillis(...)` 调整。

::: warning 避免重复计费
`generateAndWait` 内部会调用 `generate`。已经提交过的请求应使用原任务编号调用 `getResult`。若提交时连接中断，应先核查服务商侧是否已创建任务。
:::

## 生成方式

未设置 `generationMode` 时，框架合计 `referenceImage` 和 `referenceImages` 的输入位置。没有图片时使用文本，一张时使用单图，两个及以上位置时使用多视图。显式指定的模式与数量冲突时，框架会在提交前返回错误。

| `ThreeDGenerationMode` | 请求示例 | 注意事项 |
| --- | --- | --- |
| `TEXT_TO_3D` | `request.setPrompt("一艘单桅木帆船")` | 选择支持文生 3D 的模型 |
| `IMAGE_TO_3D` | `request.setReferenceImage(Image.ofUrl(url))` | Gitee AI 和 Seed3D 不接受附加的自然语言提示词 |
| `MULTIVIEW_TO_3D` | 按视角顺序多次调用 `request.addReferenceImage(...)` | 不同服务商对顺序、空位和视角名称的要求不同 |

多视图建议统一使用列表，避免混用单图字段和列表造成顺序差异。直接调用模型时，部分适配器支持图片字节或 Base64。通过持久化 Handler 提交时，参考图应使用可信、有效期足够长的 HTTP(S) 地址。

## 请求参数

| `GenerateThreeDRequest` 字段 | Java 类型 | 用法 |
| --- | --- | --- |
| `model` | `String` | 覆盖本次提交的默认模型 |
| `generationMode` | `ThreeDGenerationMode` | 指定生成方式，省略时自动推断 |
| `prompt`、`negativePrompt` | `String` | 描述物体及需要避免的内容 |
| `referenceImage` | `Image` | 单张参考图 |
| `referenceImages` | `List<Image>` | 按顺序提供同一对象的多个视角 |
| `targetFormats` | `List<String>` | 用 `addTargetFormat` 添加目标格式，多数适配器仅接受一种 |
| `texture` | `Boolean` | 控制是否生成纹理 |
| `pbr` | `Boolean` | 控制是否生成基于物理的渲染材质 |
| `polygonCount` | `Integer` | 目标面数或面数上限，取决于模型 |
| `seed` | `Integer` | 模型支持时指定随机种子 |
| `options` | `Map<String, Object>` | 用 `addOption` 提供服务商扩展参数 |

可选字段留空可沿用适配器或服务商默认值。某些适配器会拒绝不支持的字段，即使传入 `false` 也可能报错。例如 Seed3D 的网格细分应使用 `request.addOption("subdivisionlevel", "low")`，不要同时设置 `polygonCount`。

## 任务状态与异常

| `ThreeDTaskStatus` | 是否终态 | 处理方式 |
| --- | :---: | --- |
| `SUBMITTED` | 否 | 保存任务编号，安排查询 |
| `QUEUED` | 否 | 服务商正在排队，按间隔查询 |
| `RUNNING` | 否 | 生成中，`getProgress()` 可能为空 |
| `UNKNOWN` | 否 | 尚未识别状态，检查错误信息并限制总等待时间 |
| `SUCCEEDED` | 是 | 检查资产列表，下载并保存需要的文件 |
| `FAILED` | 是 | 检查 `getErrorCode()` 和 `getErrorMessage()` |
| `CANCELED` | 是 | 停止查询 |
| `TIMED_OUT` | 是 | 本地等待结束，远端可能仍在执行，可用原编号复查 |

`isTerminal()` 表示本轮跟踪已结束。只有 `SUCCEEDED` 表示生成成功。若需要排查错误，可查看适配器提供的元数据，例如 `getMetadata("provider.response")`。原始响应可能包含签名 URL，请勿整段写入日志。

## 下载 3D 资源

一个任务可返回多个文件。遍历 `getAssets()`，根据 `getFormat()` 和 `getMimeType()` 选择文件。`getThumbnailUrl()` 是可选预览图，`getUrl()` 是模型或压缩包的下载地址。

```java
for (ThreeDAsset asset : result.getAssets()) {
    if ("zip".equalsIgnoreCase(asset.getFormat())
            || "application/zip".equalsIgnoreCase(asset.getMimeType())) {
        asset.writeToFile(new java.io.File("output/model.zip"));
        break;
    }
    if ("glb".equalsIgnoreCase(asset.getFormat())) {
        asset.writeToFile(new java.io.File("output/model.glb"));
        break;
    }
}
```

`getBytes()` 仅读取已有字节，`readBytes()` 在没有缓存时会下载文件，`writeToFile(...)` 会创建所需父目录并保存文件。大模型下载会占用内存，请控制并发，并在临时地址失效前转存。ZIP 需要先解压才能导入查看器。

## 下一步

- [快速开始与 Three.js 预览](./getting-started)
- [持久化异步任务与重启恢复](../async-task/three-d)
