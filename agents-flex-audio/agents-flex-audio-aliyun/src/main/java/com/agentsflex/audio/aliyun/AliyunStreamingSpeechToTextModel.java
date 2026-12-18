/*
 *  Copyright (c) 2023-2026, Agents-Flex (fuhai999@gmail.com).
 *  <p>
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *  <p>
 *  http://www.apache.org/licenses/LICENSE-2.0
 *  <p>
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */
package com.agentsflex.audio.aliyun;

import com.agentsflex.core.audio.stt.AbstractStreamingSpeechToTextModel;
import com.agentsflex.core.audio.stt.SpeechToTextOptions;
import com.agentsflex.core.audio.stt.SpeechToTextResponse;
import com.agentsflex.core.audio.stt.SpeechToTextSegment;
import com.agentsflex.core.util.StringUtil;
import com.alibaba.nls.client.protocol.InputFormatEnum;
import com.alibaba.nls.client.protocol.NlsClient;
import com.alibaba.nls.client.protocol.SampleRateEnum;
import com.alibaba.nls.client.protocol.asr.SpeechTranscriber;
import com.alibaba.nls.client.protocol.asr.SpeechTranscriberListener;
import com.alibaba.nls.client.protocol.asr.SpeechTranscriberResponse;

import java.io.IOException;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 阿里云实时语音识别适配器，负责 NLS 会话管理、音频发送和识别事件转换。
 */
public class AliyunStreamingSpeechToTextModel extends AbstractStreamingSpeechToTextModel {

    /**
     * 阿里云 NLS 实时识别的默认 WebSocket 地址。
     */
    private static final String DEFAULT_WEBSOCKET_URL = "wss://nls-gateway.cn-shanghai.aliyuncs.com/ws/v1";

    /**
     * 服务商认证信息和识别配置，供会话初始化使用。
     */
    private final AliyunSpeechToTextConfig config;
    /**
     * 阿里云 NLS 客户端，负责创建和管理实时识别连接。
     */
    private NlsClient nlsClient;
    /**
     * 阿里云实时识别器，负责接收音频并回调识别事件。
     */
    private SpeechTranscriber speechTranscriber;
    /**
     * 会话结束标记，用于避免重复执行音频流结束操作。
     */
    private final AtomicBoolean finished = new AtomicBoolean(false);

    /**
     * 使用阿里云配置创建流式识别适配器。
     */
    public AliyunStreamingSpeechToTextModel(AliyunSpeechToTextConfig config) {
        this.config = config;
    }

    /**
     * 返回当前阿里云识别配置。
     */
    public AliyunSpeechToTextConfig getConfig() {
        return config;
    }

    /**
     * 初始化阿里云实时识别会话并启动服务端识别器。
     */
    @Override
    public synchronized void init(SpeechToTextOptions options) {
        if (speechTranscriber != null) {
            return;
        }

        this.options = options != null ? options : new SpeechToTextOptions();
        try {
            String token = config.createToken();
            nlsClient = new NlsClient(toWebSocketUrl(config.getEndpoint()), token);
            speechTranscriber = new SpeechTranscriber(nlsClient, new SpeechTranscriberListener() {
                /** 阿里云识别会话启动后派发统一的会话启动事件。 */
                @Override
                public void onTranscriberStart(SpeechTranscriberResponse response) {
                    fireOnStart();
                }

                /** 接收阿里云句子开始事件，中间文本由结果变更回调提供。 */
                @Override
                public void onSentenceBegin(SpeechTranscriberResponse response) {
                    // 一句话开始，中间结果会通过 onTranscriptionResultChange 返回
                }

                /** 将阿里云确认的句子转换为统一响应并派发最终结果。 */
                @Override
                public void onSentenceEnd(SpeechTranscriberResponse response) {
                    String text = response.getTransSentenceText();
                    if (StringUtil.noText(text)) {
                        return;
                    }
                    SpeechToTextResponse result = buildResponse(response);
                    result.putMetadata("final", true);
                    fireOnResult(result);
                }

                /** 按用户选项将阿里云文本变更事件转换为中间结果。 */
                @Override
                public void onTranscriptionResultChange(SpeechTranscriberResponse response) {
                    String text = response.getTransSentenceText();
                    if (StringUtil.noText(text)) {
                        return;
                    }
                    if (!AliyunStreamingSpeechToTextModel.this.options.getEnableIntermediateResultOrDefault(true)) {
                        return;
                    }
                    SpeechToTextResponse result = buildResponse(response);
                    result.putMetadata("final", false);
                    fireOnPartialResult(result);
                }

                /** 将阿里云服务端完成事件转发为会话完成通知。 */
                @Override
                public void onTranscriptionComplete(SpeechTranscriberResponse response) {
                    fireOnComplete();
                }

                /** 将阿里云服务端失败信息转换为统一错误事件。 */
                @Override
                public void onFail(SpeechTranscriberResponse response) {
                    fireOnError(new RuntimeException("Aliyun streaming speech recognition failed: status="
                        + response.getStatus() + ", statusText=" + response.getStatusText()
                        + ", taskId=" + response.getTaskId()));
                }
            });

            speechTranscriber.setAppKey(config.getAppKey());
            speechTranscriber.setFormat(toInputFormat(this.options.getFormatOrDefault("pcm")));
            speechTranscriber.setSampleRate(toSampleRate(this.options.getSampleRateOrDefault(16000)));
            speechTranscriber.setEnableIntermediateResult(this.options.getEnableIntermediateResultOrDefault(true));
            speechTranscriber.setEnablePunctuation(this.options.getEnablePunctuationOrDefault(true));
            speechTranscriber.setEnableITN(this.options.getEnableItnOrDefault(true));
            speechTranscriber.start();
        } catch (Exception e) {
            fireOnError(e);
            closeQuietly();
            throw new RuntimeException("Failed to start Aliyun streaming speech recognition", e);
        }
    }

    /**
     * 把回调中的文本、时间和置信度映射到统一响应及结构化片段。
     */
    private SpeechToTextResponse buildResponse(SpeechTranscriberResponse response) {
        SpeechToTextResponse result = new SpeechToTextResponse();
        result.setResult(response.getTransSentenceText());
        result.putMetadataIfPresent("sentenceIndex", response.getTransSentenceIndex());
        result.putMetadataIfPresent("beginTime", response.getSentenceBeginTime());
        result.putMetadataIfPresent("endTime", response.getTransSentenceTime());
        result.putMetadataIfPresent("confidence", response.getConfidence());
        SpeechToTextSegment segment = new SpeechToTextSegment(response.getTransSentenceText());
        segment.setStartTimeMs(asLong(response.getSentenceBeginTime()));
        segment.setEndTimeMs(asLong(response.getTransSentenceTime()));
        segment.setConfidence(response.getConfidence());
        result.addSegment(segment);
        return result;
    }

    /**
     * 将服务商返回的时间值转换为 Long；缺失时返回空值。
     */
    private Long asLong(Number value) {
        return value != null ? value.longValue() : null;
    }

    /**
     * 向已初始化的流式识别会话发送一段音频数据。
     */
    @Override
    public void sendAudio(byte[] audioData) {
        if (audioData == null || audioData.length == 0) {
            return;
        }
        ensureInitialized();
        speechTranscriber.send(audioData);
    }

    /**
     * 首次发送音频前惰性创建识别会话，避免重复初始化已有识别器。
     */
    private synchronized void ensureInitialized() {
        if (speechTranscriber == null) {
            init(new SpeechToTextOptions());
        }
    }

    /**
     * 结束音频输入并等待阿里云返回最终识别结果，超时时长以毫秒计。
     */
    @Override
    public void finish(long timeoutMillis) {
        if (!finished.compareAndSet(false, true)) {
            return;
        }
        SpeechTranscriber transcriber = this.speechTranscriber;
        if (transcriber == null) {
            return;
        }
        try {
            transcriber.stop(timeoutMillis);
            fireOnComplete();
        } catch (Exception e) {
            fireOnError(e);
            throw new RuntimeException("Failed to stop Aliyun streaming speech recognition", e);
        }
    }

    /**
     * 释放识别器及 NLS 客户端等会话资源。
     */
    @Override
    public void close() throws IOException {
        closeQuietly();
    }

    /**
     * 尽力停止并释放识别器和 NLS 客户端，关闭异常不会继续传播。
     */
    private void closeQuietly() {
        SpeechTranscriber transcriber = this.speechTranscriber;
        this.speechTranscriber = null;
        if (transcriber != null) {
            try {
                if (!finished.getAndSet(true)) {
                    try {
                        transcriber.stop(2000L);
                    } catch (Exception ignored) {
                        // ignore stop failure while closing
                    }
                }
                transcriber.close();
            } catch (Exception ignored) {
                // ignore close failure
            }
        }

        NlsClient client = this.nlsClient;
        this.nlsClient = null;
        if (client != null) {
            try {
                client.shutdown();
            } catch (Exception ignored) {
                // ignore shutdown failure
            }
        }
    }

    /**
     * 将服务端点转换为 NLS WebSocket 地址并补齐实时识别路径。
     */
    static String toWebSocketUrl(String endpoint) {
        if (StringUtil.noText(endpoint)) {
            return DEFAULT_WEBSOCKET_URL;
        }
        String url = endpoint.trim();
        if (url.startsWith("https://")) {
            url = "wss://" + url.substring("https://".length());
        } else if (url.startsWith("http://")) {
            url = "ws://" + url.substring("http://".length());
        }
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        if (!url.endsWith("/ws/v1")) {
            url = url + "/ws/v1";
        }
        return url;
    }

    /**
     * 将音频格式映射为阿里云 SDK 枚举，不支持时抛出参数错误。
     */
    static InputFormatEnum toInputFormat(String format) {
        String value = StringUtil.hasText(format) ? format.trim().toUpperCase(Locale.ROOT) : "PCM";
        if ("OPU".equals(value)) {
            value = "OPUS";
        }
        try {
            return InputFormatEnum.valueOf(value);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unsupported audio format for Aliyun streaming STT: " + format, e);
        }
    }

    /**
     * 将采样率映射为阿里云 SDK 枚举，不支持时抛出参数错误。
     */
    static SampleRateEnum toSampleRate(int sampleRate) {
        switch (sampleRate) {
            case 8000:
                return SampleRateEnum.SAMPLE_RATE_8K;
            case 16000:
                return SampleRateEnum.SAMPLE_RATE_16K;
            case 24000:
                return SampleRateEnum.SAMPLE_RATE_24K;
            case 48000:
                return SampleRateEnum.SAMPLE_RATE_48K;
            default:
                throw new IllegalArgumentException("Unsupported sample rate for Aliyun streaming STT: " + sampleRate
                    + " (supported: 8000, 16000, 24000, 48000)");
        }
    }
}
