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

import com.agentsflex.core.audio.stt.SpeechToTextModel;
import com.agentsflex.core.audio.stt.SpeechToTextRequest;
import com.agentsflex.core.audio.stt.SpeechToTextResponse;
import com.agentsflex.core.audio.stt.SpeechToTextSegment;
import com.tencent.asr.model.AsrConfig;
import com.tencent.asr.model.FlashRecognitionRequest;
import com.tencent.asr.model.FlashRecognitionResponse;
import com.tencent.asr.service.FlashRecognizer;

import java.util.List;

/**
 * 腾讯云非流式语音识别适配器，负责请求识别并映射句子、时间和说话人信息。
 */
public class TencentSpeechToTextModel implements SpeechToTextModel {
    /**
     * 服务商认证信息和识别配置，供请求构造及会话初始化使用。
     */
    private TencentSpeechToTextConfig config;

    /**
     * 使用腾讯云认证和识别配置创建非流式识别适配器。
     */
    public TencentSpeechToTextModel(TencentSpeechToTextConfig config) {
        this.config = config;
    }

    /**
     * 返回当前服务商配置，供调用方检查或复用。
     */
    public TencentSpeechToTextConfig getConfig() {
        return config;
    }

    /**
     * 替换服务商配置，后续请求将使用传入的配置。
     */
    public void setConfig(TencentSpeechToTextConfig config) {
        this.config = config;
    }

    /**
     * 执行一次非流式语音识别，并将服务商响应转换为统一响应结构。
     */
    @Override
    public SpeechToTextResponse stt(SpeechToTextRequest request) {
        SpeechToTextResponse response = new SpeechToTextResponse();
        AsrConfig asrConfig = AsrConfig.builder().appId(config.getAppId())
            .secretId(config.getSecretId())
            .secretKey(config.getSecretKey())
            .build();
        FlashRecognizer recognizer = new FlashRecognizer(asrConfig);
        byte[] data = request.getAudioBytes();
        FlashRecognitionRequest recognitionRequest = FlashRecognitionRequest.initialize();
        recognitionRequest.setEngineType(request.getOptions().getMetadata("engineModel",
            String.class, config.getEngineModel()));
        recognitionRequest.setFirstChannelOnly(1);
        recognitionRequest.setVoiceFormat(request.getOptions().getFormatOrDefault(request.guessAudioFormat()));
        recognitionRequest.setSpeakerDiarization(request.getOptions().getEnableSpeakerDiarizationOrDefault(false) ? 1 : 0);
        recognitionRequest.setFilterDirty(0);
        recognitionRequest.setFilterModal(0);
        recognitionRequest.setFilterPunc(0);
        recognitionRequest.setConvertNumMode(1);
        recognitionRequest.setWordInfo(1);
        FlashRecognitionResponse flashRecognitionResponse = recognizer.recognize(recognitionRequest, data);
        List<FlashRecognitionResponse.FlashRecognitionResult> flashResult = flashRecognitionResponse.getFlashResult();
        if (flashResult != null && !flashResult.isEmpty()) {
            FlashRecognitionResponse.FlashRecognitionResult flashRecognitionResult = flashResult.get(0);
            if (flashRecognitionResult != null) {
                response.addResult(flashRecognitionResult.getText());
                if (flashRecognitionResult.getSentenceList() != null
                    && !flashRecognitionResult.getSentenceList().isEmpty()) {
                    // 有句子明细时保留服务商提供的时间和说话人字段。
                    int sentenceIndex = 0;
                    for (FlashRecognitionResponse.FlashRecognitionSentence sentence
                        : flashRecognitionResult.getSentenceList()) {
                        if (sentence == null) {
                            continue;
                        }
                        SpeechToTextSegment segment = new SpeechToTextSegment(sentence.getText());
                        segment.setId(String.valueOf(sentenceIndex++));
                        segment.setStartTimeMs(sentence.getStartTime());
                        segment.setEndTimeMs(sentence.getEndTime());
                        segment.setSpeakerId(sentence.getSpeakerId() == null
                            ? null : sentence.getSpeakerId().toString());
                        response.addSegment(segment);
                    }
                } else if (flashRecognitionResult.getText() != null) {
                    // 无句子明细时回退为单个整体文本片段，维持响应结构一致。
                    response.addSegment(new SpeechToTextSegment(flashRecognitionResult.getText()));
                }
                response.setTranscript(response.getResult());
            }
        } else {
            response.setSuccess(false);
            response.setMessage(flashRecognitionResponse.getMessage());
        }
        return response;
    }


}
