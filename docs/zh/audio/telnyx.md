<div v-pre>

# Telnyx TTS 和 STT

## 概述

`agents-flex-audio-telnyx` 通过 [Telnyx](https://developers.telnyx.com/docs/voice/tts/rest-api) 的 REST API 提供：

- **语音合成（TTS）**：`TelnyxTextToSpeechModel`
- **语音识别（STT）**：`TelnyxSpeechToTextModel`

本模块暂未提供流式 TTS / STT。

## 添加依赖

```xml
<dependency>
    <groupId>com.agentsflex</groupId>
    <artifactId>agents-flex-audio-telnyx</artifactId>
    <version>${agents-flex.version}</version>
</dependency>
```

## 语音合成

```java
TelnyxTextToSpeechConfig config = new TelnyxTextToSpeechConfig();
config.setApiKey(System.getenv("TELNYX_API_KEY"));

TextToSpeechModel model = new TelnyxTextToSpeechModel(config);
TextToSpeechResponse response = model.tts(new TextToSpeechRequest("Hello from Agents-Flex."));
response.writeTo(new File("output/hello.mp3"));
```

`TextToSpeechOptions` 与请求参数的对应关系：

| 选项 | 说明 |
|------|------|
| `voice` | 完整的音色 ID，格式为 `Telnyx.<模型>.<音色>`，可通过 `GET https://api.telnyx.com/v2/text-to-speech/voices` 查询 |
| `format` | 默认 `mp3`。`Telnyx.Ultra` 音色支持 `mp3` 和 `pcm`，不支持 `wav` |
| `sampleRate` | 采样率（Hz） |
| `speed` | 语速倍率，`Telnyx.Ultra` 音色支持 0.6 到 1.5 |

不同音色模型支持的格式和采样率不同，详见 [Telnyx 文档](https://developers.telnyx.com/docs/voice/tts/providers/telnyx)。`model` 和 `volume` 选项不会发送。

## 语音识别

```java
TelnyxSpeechToTextConfig config = new TelnyxSpeechToTextConfig();
config.setApiKey(System.getenv("TELNYX_API_KEY"));

SpeechToTextRequest request = new SpeechToTextRequest();
request.setAudioFile(new File("output/hello.mp3"));

SpeechToTextResponse response = new TelnyxSpeechToTextModel(config).stt(request);
System.out.println(response.getTranscript());
```

- 默认模型为 `openai/whisper-large-v3-turbo`，可通过 `config.setModel(...)` 或 `options.putMetadata("model", ...)` 修改。
- 语言可通过 `options.putMetadata("language", "en")` 指定。`distil-whisper/distil-large-v2` 不接受该参数，设置后会返回 HTTP 400。
- 仅设置 `audioUrl` 时，由 Telnyx 直接下载音频。
- `openai/whisper-large-v3-turbo` 返回的分段结束时间为 0，此时 `endTimeMs` 为空。需要结束时间时可使用 `distil-whisper/distil-large-v2`（仅英语）。

</div>
