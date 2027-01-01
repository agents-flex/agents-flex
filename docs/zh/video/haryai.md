# HaryAI 视频生成

`agents-flex-video-haryai` 是 Agents-Flex 对 [HaryAI](https://haryai.com/zh/docs/video) 视频接口的适配模块。HaryAI 是第三方 API 网关，Seedance 模型的接口与火山引擎方舟的视频任务接口格式相同，因此本模块复用 `agents-flex-video-volcengine` 的提交和查询实现。支持文生视频、首帧图生视频、首尾帧和参考图片。

## 添加依赖

```xml
<dependency>
    <groupId>com.agentsflex</groupId>
    <artifactId>agents-flex-video-haryai</artifactId>
    <version>${agents-flex.version}</version>
</dependency>
```

## 创建模型

使用自己的 HaryAI API Key，生成费用由该账号支付。Key 在 [HaryAI 控制台](https://haryai.com/zh/dashboard)创建，应通过环境变量或密钥管理服务注入，模块不会自行读取环境变量。

```java
import com.agentsflex.video.haryai.HaryAIVideoModel;
import com.agentsflex.video.haryai.HaryAIVideoModelConfig;
import com.agentsflex.video.haryai.HaryAIVideoModels;

HaryAIVideoModelConfig config = new HaryAIVideoModelConfig();
config.setApiKey(System.getenv("HARYAI_API_KEY"));
config.setModel(HaryAIVideoModels.SEEDANCE_2_6_FLASH);

HaryAIVideoModel videoModel = new HaryAIVideoModel(config);
```

## 生成视频

```java
GenerateVideoRequest request = new GenerateVideoRequest();
request.setPrompt("一只纸船漂过清晨的池塘，镜头缓慢跟随");
request.setResolution("720p");
request.setAspectRatio("16:9");
request.setDuration(5);

VideoResponse response = videoModel.generateAndWait(request);
if (response.getStatus() == VideoTaskStatus.SUCCEEDED) {
    response.getVideo().writeToFile(new File("output/haryai.mp4"));
}
```

请设置 `duration`：不设置时，任务结束前会按该模型的最长时长预扣余额。图生视频设置 `firstFrame`，首尾帧再设置 `lastFrame`，参考图片使用 `addReferenceImage`。

## 支持的模型

| 模型常量 | 分辨率 | 时长（秒） |
| --- | --- | --- |
| `SEEDANCE_2_6` | 720p、1080p | 4–30 |
| `SEEDANCE_2_6_FLASH`（默认） | 480p、720p、1080p | 4–30 |
| `SEEDANCE_2_5` | 480p、720p、1080p | 4–30 |
| `SEEDANCE_2_5_FLASH` | 480p、720p | 4–30 |
| `SEEDANCE_2_0` | 480p、720p、1080p | 4–15 |
| `SEEDANCE_2_0_FAST` | 480p、720p | 4–15 |
| `SEEDANCE_2_0_MINI` | 480p、720p | 4–15 |

可用模型以 `GET https://api.haryai.com/v1/models`（需要 Key）为准。其他使用同一接口格式的模型可以直接填写名称，分辨率和时长由服务端校验。

`sourceVideo` 和 `audioUrl` 暂不支持，设置后会在提交前返回错误。

## 错误处理

- 服务端拒绝提交（例如余额不足、参数错误）时返回 `FAILED`，错误信息来自服务端。
- 提交时连接中断，任务可能已经开始。接口没有幂等键，重新提交前请先在 HaryAI 控制台确认，避免重复生成。
- 查询时遇到限流或 5xx 返回 `UNKNOWN` 并保留任务 ID，可继续查询。
- 视频地址 24 小时后失效，请及时保存。

接口定义以 [HaryAI 视频文档](https://haryai.com/zh/docs/video)为准。
