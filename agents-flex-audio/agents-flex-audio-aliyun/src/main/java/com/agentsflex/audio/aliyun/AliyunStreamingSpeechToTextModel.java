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
 * 阿里云实时语音识别模型，基于 NLS SpeechTranscriber 实现。
 */
public class AliyunStreamingSpeechToTextModel extends AbstractStreamingSpeechToTextModel {

    private static final String DEFAULT_WEBSOCKET_URL = "wss://nls-gateway.cn-shanghai.aliyuncs.com/ws/v1";

    private final AliyunSpeechToTextConfig config;
    private NlsClient nlsClient;
    private SpeechTranscriber speechTranscriber;
    private final AtomicBoolean finished = new AtomicBoolean(false);

    public AliyunStreamingSpeechToTextModel(AliyunSpeechToTextConfig config) {
        this.config = config;
    }

    public AliyunSpeechToTextConfig getConfig() {
        return config;
    }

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
                @Override
                public void onTranscriberStart(SpeechTranscriberResponse response) {
                    fireOnStart();
                }

                @Override
                public void onSentenceBegin(SpeechTranscriberResponse response) {
                    // 一句话开始，中间结果会通过 onTranscriptionResultChange 返回
                }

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

                @Override
                public void onTranscriptionComplete(SpeechTranscriberResponse response) {
                    fireOnComplete();
                }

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

    private Long asLong(Number value) {
        return value != null ? value.longValue() : null;
    }

    @Override
    public void sendAudio(byte[] audioData) {
        if (audioData == null || audioData.length == 0) {
            return;
        }
        ensureInitialized();
        speechTranscriber.send(audioData);
    }

    private synchronized void ensureInitialized() {
        if (speechTranscriber == null) {
            init(new SpeechToTextOptions());
        }
    }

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

    @Override
    public void close() throws IOException {
        closeQuietly();
    }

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
