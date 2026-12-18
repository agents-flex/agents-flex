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
package com.agentsflex.audio.tencent;

import com.agentsflex.core.audio.stt.AbstractStreamingSpeechToTextModel;
import com.agentsflex.core.audio.stt.SpeechToTextOptions;
import com.agentsflex.core.audio.stt.SpeechToTextResponse;
import com.agentsflex.core.audio.stt.SpeechToTextSegment;
import com.agentsflex.core.util.StringUtil;
import com.tencent.asrv2.AsrConstant;
import com.tencent.asrv2.SentenceItem;
import com.tencent.asrv2.SpeechRecognizer;
import com.tencent.asrv2.SpeechRecognizerListener;
import com.tencent.asrv2.SpeechRecognizerRequest;
import com.tencent.asrv2.SpeechRecognizerResponse;
import com.tencent.asrv2.SpeechRecognizerResult;
import com.tencent.core.ws.Credential;
import com.tencent.core.ws.SpeechClient;

import java.io.IOException;
import java.util.Set;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 腾讯云实时语音识别模型，基于 tencentcloud-speech-sdk-java asrv2 实现。
 */
public class TencentStreamingSpeechToTextModel extends AbstractStreamingSpeechToTextModel {

    private final TencentSpeechToTextConfig config;
    private SpeechClient speechClient;
    private SpeechRecognizer speechRecognizer;
    private final AtomicBoolean finished = new AtomicBoolean(false);
    private final Set<Integer> finalizedSentenceIds = ConcurrentHashMap.newKeySet();

    public TencentStreamingSpeechToTextModel(TencentSpeechToTextConfig config) {
        this.config = config;
    }

    public TencentSpeechToTextConfig getConfig() {
        return config;
    }

    @Override
    public synchronized void init(SpeechToTextOptions options) {
        if (speechRecognizer != null) {
            return;
        }

        this.options = options != null ? options : new SpeechToTextOptions();
        try {
            speechClient = new SpeechClient(AsrConstant.DEFAULT_RT_REQ_URL);
            Credential credential = config.toCredential();
            SpeechRecognizerRequest request = buildRequest(this.options);
            speechRecognizer = new SpeechRecognizer(speechClient, credential, request, new SpeechRecognizerListener() {
                @Override
                public void onRecognitionStart(SpeechRecognizerResponse response) {
                    fireOnStart();
                }

                @Override
                public void onRecognitionResultChange(SpeechRecognizerResponse response) {
                    dispatchResult(response, false);
                }

                @Override
                public void onSentenceBegin(SpeechRecognizerResponse response) {
                    // 一句话开始
                }

                @Override
                public void onSentenceEnd(SpeechRecognizerResponse response) {
                    dispatchResult(response, true);
                }

                @Override
                public void onRecognitionComplete(SpeechRecognizerResponse response) {
                    fireOnComplete();
                }

                @Override
                public void onFail(SpeechRecognizerResponse response) {
                    fireOnError(new RuntimeException("Tencent streaming speech recognition failed: code="
                        + response.getCode() + ", message=" + response.getMessage()
                        + ", voiceId=" + response.getVoiceId()));
                }

                @Override
                public void onMessage(SpeechRecognizerResponse response) {
                    dispatchSentenceResults(response);
                }
            });
            speechRecognizer.start();
            fireOnStart();
        } catch (Exception e) {
            fireOnError(e);
            closeQuietly();
            throw new RuntimeException("Failed to start Tencent streaming speech recognition", e);
        }
    }

    private SpeechRecognizerRequest buildRequest(SpeechToTextOptions options) {
        SpeechRecognizerRequest request = SpeechRecognizerRequest.init();
        String engineModel = options.getMetadata("engineModel", String.class, config.getEngineModel());
        request.setEngineModelType(engineModel);
        // 实时流为 PCM 原始音频
        request.setVoiceFormat(1);
        request.setVoiceId(UUID.randomUUID().toString());
        int sampleRate = options.getSampleRateOrDefault(16000);
        if (sampleRate == 8000) {
            request.setInputSampleRate(sampleRate);
        }
        request.setNeedVad(1);
        request.setFilterDirty(0);
        request.setFilterModal(0);
        request.setFilterPunc(options.getEnablePunctuationOrDefault(true) ? 0 : 1);
        request.setConvertNumMode(options.getEnableItnOrDefault(true) ? 1 : 0);
        request.setWordInfo(1);
        request.setSpeakerDiarization(options.getEnableSpeakerDiarizationOrDefault(false) ? 1 : 0);
        if (options.getEnableSpeakerDiarizationOrDefault(false)) {
            request.setResultMod(1);
        }

        if (options.getVadSilenceTime() != null) {
            request.setVadSilenceTime(options.getVadSilenceTime());
        }
        String hotwordList = options.getMetadata("hotwordList", String.class, null);
        if (StringUtil.hasText(hotwordList)) {
            request.setHotwordList(hotwordList);
        }
        String customizationId = options.getMetadata("customizationId", String.class, null);
        if (StringUtil.hasText(customizationId)) {
            request.setCustomizationId(customizationId);
        }
        String hotWordId = options.getMetadata("hotWordId", String.class, null);
        if (StringUtil.hasText(hotWordId)) {
            request.setHotWordId(hotWordId);
        }
        Integer maxSpeakTime = options.getMetadata("maxSpeakTime", Integer.class, null);
        if (maxSpeakTime != null) {
            request.setMaxSpeakTime(maxSpeakTime);
        }
        return request;
    }

    private void dispatchResult(SpeechRecognizerResponse response, boolean sentenceEnd) {
        if (!sentenceEnd && !options.getEnableIntermediateResultOrDefault(true)) {
            return;
        }
        String text = extractText(response);
        if (StringUtil.noText(text)) {
            return;
        }

        SpeechToTextResponse result = new SpeechToTextResponse();
        result.setResult(text);
        result.setTranscript(text);
        SpeechRecognizerResult sdkResult = response.getResult();
        boolean addedSegments = false;
        if (sdkResult != null) {
            result.putMetadataIfPresent("sentenceIndex", sdkResult.getIndex());
            result.putMetadataIfPresent("beginTime", sdkResult.getStartTime());
            result.putMetadataIfPresent("endTime", sdkResult.getEndTime());
            result.putMetadataIfPresent("sliceType", sdkResult.getSliceType());
        }
        if (response.getSentences() != null) {
            List<SentenceItem> sentences = response.getSentences().getSentenceList();
            if (sentences != null) {
                for (SentenceItem sentence : sentences) {
                    if (sentence == null) {
                        continue;
                    }
                    SpeechToTextSegment segment = new SpeechToTextSegment(sentence.getSentence());
                    segment.setId(sentence.getSentenceId() == null
                        ? null : sentence.getSentenceId().toString());
                    segment.setStartTimeMs(sentence.getStartTime());
                    segment.setEndTimeMs(sentence.getEndTime());
                    segment.setSpeakerId(sentence.getSpeakerId() == null
                        ? null : sentence.getSpeakerId().toString());
                    result.addSegment(segment);
                    addedSegments = true;
                }
                if (sentences.size() == 1 && sentences.get(0) != null
                    && sentences.get(0).getSpeakerId() != null) {
                    result.putMetadataIfPresent("speakerId", sentences.get(0).getSpeakerId());
                }
            }
        }
        if (!addedSegments) {
            SpeechToTextSegment segment = new SpeechToTextSegment(text);
            if (sdkResult != null) {
                segment.setId(sdkResult.getIndex() == null ? null : sdkResult.getIndex().toString());
                segment.setStartTimeMs(sdkResult.getStartTime());
                segment.setEndTimeMs(sdkResult.getEndTime());
            }
            result.addSegment(segment);
        }
        result.putMetadata("final", sentenceEnd);

        if (sentenceEnd) {
            fireOnResult(result);
        } else {
            fireOnPartialResult(result);
        }
    }

    private void dispatchSentenceResults(SpeechRecognizerResponse response) {
        if (response.getSentences() == null || response.getSentences().getSentenceList() == null) {
            return;
        }
        for (SentenceItem sentence : response.getSentences().getSentenceList()) {
            if (sentence == null || StringUtil.noText(sentence.getSentence())) {
                continue;
            }
            boolean sentenceEnd = Integer.valueOf(1).equals(sentence.getSentenceType());
            if (!sentenceEnd && !options.getEnableIntermediateResultOrDefault(true)) {
                continue;
            }
            Integer sentenceId = sentence.getSentenceId();
            if (sentenceEnd && sentenceId != null && !finalizedSentenceIds.add(sentenceId)) {
                continue;
            }

            SpeechToTextResponse result = new SpeechToTextResponse();
            result.setResult(sentence.getSentence());
            result.setTranscript(sentence.getSentence());
            result.putMetadataIfPresent("sentenceIndex", sentenceId);
            result.putMetadataIfPresent("beginTime", sentence.getStartTime());
            result.putMetadataIfPresent("endTime", sentence.getEndTime());
            result.putMetadataIfPresent("speakerId", sentence.getSpeakerId());
            result.putMetadata("final", sentenceEnd);
            SpeechToTextSegment segment = new SpeechToTextSegment(sentence.getSentence());
            segment.setId(sentenceId == null ? null : sentenceId.toString());
            segment.setStartTimeMs(sentence.getStartTime());
            segment.setEndTimeMs(sentence.getEndTime());
            segment.setSpeakerId(sentence.getSpeakerId() == null ? null : sentence.getSpeakerId().toString());
            result.addSegment(segment);
            if (sentenceEnd) {
                fireOnResult(result);
            } else {
                fireOnPartialResult(result);
            }
        }
    }

    private String extractText(SpeechRecognizerResponse response) {
        SpeechRecognizerResult sdkResult = response.getResult();
        if (sdkResult != null && StringUtil.hasText(sdkResult.getVoiceTextStr())) {
            return sdkResult.getVoiceTextStr();
        }
        if (response.getSentences() != null) {
            List<SentenceItem> sentenceList = response.getSentences().getSentenceList();
            if (sentenceList != null && !sentenceList.isEmpty()) {
                StringBuilder builder = new StringBuilder();
                for (SentenceItem item : sentenceList) {
                    if (item != null && item.getSentence() != null) {
                        builder.append(item.getSentence());
                    }
                }
                if (builder.length() > 0) {
                    return builder.toString();
                }
            }
        }
        return null;
    }

    @Override
    public void sendAudio(byte[] audioData) {
        if (audioData == null || audioData.length == 0) {
            return;
        }
        ensureInitialized();
        speechRecognizer.write(audioData);
    }

    private synchronized void ensureInitialized() {
        if (speechRecognizer == null) {
            init(new SpeechToTextOptions());
        }
    }

    @Override
    public void finish(long timeoutMillis) {
        if (!finished.compareAndSet(false, true)) {
            return;
        }
        SpeechRecognizer recognizer = this.speechRecognizer;
        if (recognizer == null) {
            return;
        }
        try {
            recognizer.stop(timeoutMillis);
            fireOnComplete();
        } catch (Exception e) {
            fireOnError(e);
            throw new RuntimeException("Failed to stop Tencent streaming speech recognition", e);
        }
    }

    @Override
    public void close() throws IOException {
        closeQuietly();
    }

    private synchronized void closeQuietly() {
        SpeechRecognizer recognizer = this.speechRecognizer;
        this.speechRecognizer = null;
        if (recognizer != null) {
            try {
                if (!finished.getAndSet(true)) {
                    try {
                        recognizer.stop(2000L);
                    } catch (Exception ignored) {
                        // ignore stop failure while closing
                    }
                }
                recognizer.close();
            } catch (Exception ignored) {
                // ignore close failure
            }
        }

        SpeechClient client = this.speechClient;
        this.speechClient = null;
        if (client != null) {
            try {
                client.shutdown();
            } catch (Exception ignored) {
                // ignore shutdown failure
            }
        }
    }
}
