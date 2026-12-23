# loopling 视频生成

`agents-flex-video-loopling` 是 Agents-Flex 对 [loopling](https://loopling.ai/developers?lang=zh) 视频接口的适配模块，支持文生视频、首帧图生视频、首尾帧和参考图片。

## 添加依赖

```xml
<dependency>
    <groupId>com.agentsflex</groupId>
    <artifactId>agents-flex-video-loopling</artifactId>
    <version>${agents-flex.version}</version>
</dependency>
```

## 创建模型

使用自己的 loopling API Key，生成费用由该账号支付。Key 在 [loopling 控制台](https://loopling.ai/developers/keys?lang=zh)创建，应通过环境变量或密钥管理服务注入。

```java
import com.agentsflex.video.loopling.LooplingVideoModel;
import com.agentsflex.video.loopling.LooplingVideoModelConfig;
import com.agentsflex.video.loopling.LooplingVideoModels;

LooplingVideoModelConfig config = new LooplingVideoModelConfig();
config.setApiKey(System.getenv("LOOPLING_API_KEY"));
config.setModel(LooplingVideoModels.HAPPYWAN);

LooplingVideoModel videoModel = new LooplingVideoModel(config);
```

模块只读取 `config.apiKey`，不会自行读取环境变量。服务地址固定为 `https://loopling.ai/v1`，设置其他地址时请求会被拒绝，避免 Key 被发送到别处。

## 生成视频

```java
GenerateVideoRequest request = new GenerateVideoRequest();
request.setPrompt("一只纸船漂过清晨的池塘，镜头缓慢跟随");
request.setResolution("480p");
request.setAspectRatio("16:9");
request.setDuration(5);

VideoResponse response = videoModel.generateAndWait(request);
if (response.getStatus() == VideoTaskStatus.SUCCEEDED) {
    response.getVideo().writeToFile(new File("output/loopling.mp4"));
}
```

图生视频设置 `firstFrame`，首尾帧再设置 `lastFrame`，参考图片使用 `addReferenceImage`；首尾帧和参考图片不能同时使用。图片可以是公网 URL，也可以是 `Image.ofBytes` 提供的本地图片，后者会先逐个上传到 loopling。

## 支持的模型

| 模型常量 | 分辨率 | 时长（秒） | 首帧 / 尾帧 | 参考图片 |
| --- | --- | --- | --- | --- |
| `PIXVERSE_V7` | 480p、720p、1080p、2k | 4–60 | 仅首帧 | 30 |
| `OMNI_1_2_FLASH` | 720p、1080p、4k | 3–15 | 支持 | 6 |
| `SEEDANCE_2_6` | 720p、1080p、4k | 4–30 | 支持 | 30 |
| `SEEDANCE_2_6_FLASH` | 480p、720p、1080p | 4–30 | 支持 | 10 |
| `KLING_4_5` | 480p、1080p | 3–45 | 支持 | 不支持 |
| `KLING_4_0` | 720p、1080p | 4–30 | 支持 | 10 |
| `SEEDANCE_2_0_MINI` | 480p、720p | 4–15 | 支持 | 9 |
| `HAPPYWAN` | 480p、720p、1080p | 2–45 | 支持 | 50 |
| `MAGI_2` | 1080p | 4–30 | 不支持 | 10 |
| `SEEDANCE_2_5_FLASH` | 480p、720p | 4–30 | 支持 | 10 |
| `SEEDANCE_2_5`（默认） | 480p、720p、1080p、4k | 4–30 | 支持 | 30 |
| `SEEDANCE_2_0` | 480p、720p、1080p、4k | 4–15 | 支持 | 9 |
| `SEEDANCE_2_0_FAST` | 480p、720p | 4–15 | 支持 | 9 |

`OMNI_1_2_FLASH`、`KLING_4_5` 和 `MAGI_2` 生成的视频始终有声音，设置 `generateAudio=false` 会被服务端拒绝。当前可用的模型和单价以 `GET https://loopling.ai/v1/models` 为准，该接口不需要 Key；新模型可以直接使用名称。

## 请求字段映射

| 统一字段 | loopling 字段 |
| --- | --- |
| `prompt`、`duration`、`resolution`、`seed`、`watermark` | 同名字段 |
| `aspectRatio` | `aspect_ratio` |
| `generateAudio` | `generate_audio` |
| `firstFrame` / `lastFrame` | `first_frame_url` / `last_frame_url` |
| `referenceImages` | `reference_image_urls` |
| `options` | 合并到请求顶层，例如 `webhook_url`、`user` |

`resolution` 默认 `720p`（`KLING_4_5` 和 `MAGI_2` 为 `1080p`），`duration` 默认 5 秒（`HAPPYWAN` 必须设置）。不支持 `sourceVideo`、`audioUrl` 和像素宽高，设置后会在提交前返回错误；`negativePrompt`、`fps`、`promptExtend` 和 `cameraFixed` 会被忽略。

请求体包含 `"metadata": {"client": "agents-flex"}`，用于让 loopling 识别调用来自哪个集成，不包含任何用户信息。

## 等待时长与费用

`config.timeoutMillis` 默认为 0：`generateAndWait(request)` 跟随服务端返回的 `deadline_at`，最晚等到该时间之后一分钟。设置为大于 0 的值，或调用三个参数的 `generateAndWait`，则使用固定时长；提前停止等待不会取消任务，也不会免除费用。

服务端的原始字段保存在响应元数据中，例如 `response.getMetadata("progress")` 和完成后的实际费用 `response.getMetadata("usd_payg_charged")`。

## 错误处理

| 情况 | 结果 |
| --- | --- |
| 服务端明确拒绝提交 | `FAILED`，错误信息来自服务端，未计费 |
| 提交时连接中断、409、500 或网关错误页 | 抛出 `ModelException`，任务可能已经开始 |
| 查询时连接中断、限流、5xx 或 Key 失效 | `UNKNOWN`，保留任务 ID，可继续查询 |
| 任务结束为 `failed` / `cancelled` | `FAILED` / `CANCELED`，未计费 |
| 本地等待超时 | `TIMED_OUT`，保留任务 ID，可继续查询 |

每次提交都会发送一个随机的 `Idempotency-Key`。提交结果不明确时，异常消息中包含这个键，用它重新提交同一请求会取回原来的任务，不会重复生成：

```java
request.addOption(LooplingVideoModel.IDEMPOTENCY_KEY, "order-42");
```

也可以像上面这样预先设置自己的键，这样进程崩溃后仍能安全重试。提交被拒绝或任务失败后，重试需要使用新的键。

视频下载失败时，用任务 ID 再次调用 `getResult()` 会得到新的下载地址，不会再次计费。

## 在线测试

在线测试默认跳过。设置 `LOOPLING_API_KEY` 后会生成一个 2 秒的 480p 视频并产生费用：

```bash
export LOOPLING_API_KEY=your-api-key

mvn -pl agents-flex-video/agents-flex-video-loopling \
    -am \
    -Dtest=LooplingVideoModelIntegrationTest \
    -Dsurefire.failIfNoSpecifiedTests=false \
    test
```

视频保存到 `agents-flex-video/agents-flex-video-loopling/target/loopling-generated.mp4`。

接口定义以 [loopling 开发文档](https://loopling.ai/developers/docs?lang=zh)为准。
