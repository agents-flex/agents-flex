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
package com.agentsflex.core.audio.stt;

import com.agentsflex.core.util.Metadata;
import com.agentsflex.core.util.StringUtil;

public class SpeechToTextOptions extends Metadata {

    /**
     * The output format (e.g., "mp3", "wav").
     */
    private String format;
    /**
     * 采样率
     */
    private Integer sampleRate;

    /**
     * 是否返回中间识别结果（实时文本），默认 true。
     */
    private Boolean enableIntermediateResult;

    /**
     * 是否启用标点符号，默认 true。
     */
    private Boolean enablePunctuation;

    /**
     * 是否启用逆文本规范化（ITN，如数字、日期转换），默认 true。
     */
    private Boolean enableItn;

    /**
     * 静音判停时间（毫秒），为空时使用各服务商默认值。
     */
    private Integer vadSilenceTime;
    /**
     * Whether to identify anonymous speaker turns when the provider supports diarization.
     */
    private Boolean enableSpeakerDiarization;

    public SpeechToTextOptions() {
    }

    public String getFormat() {
        return format;
    }

    public String getFormatOrDefault(String defaultValue) {
        return StringUtil.hasText(format) ? format : defaultValue;
    }

    public void setFormat(String format) {
        this.format = format;
    }

    public Integer getSampleRate() {
        return sampleRate;
    }

    public int getSampleRateOrDefault(int defaultValue) {
        return sampleRate != null ? sampleRate : defaultValue;
    }

    public void setSampleRate(Integer sampleRate) {
        this.sampleRate = sampleRate;
    }

    public Boolean getEnableIntermediateResult() {
        return enableIntermediateResult;
    }

    public boolean getEnableIntermediateResultOrDefault(boolean defaultValue) {
        return enableIntermediateResult != null ? enableIntermediateResult : defaultValue;
    }

    public void setEnableIntermediateResult(Boolean enableIntermediateResult) {
        this.enableIntermediateResult = enableIntermediateResult;
    }

    public Boolean getEnablePunctuation() {
        return enablePunctuation;
    }

    public boolean getEnablePunctuationOrDefault(boolean defaultValue) {
        return enablePunctuation != null ? enablePunctuation : defaultValue;
    }

    public void setEnablePunctuation(Boolean enablePunctuation) {
        this.enablePunctuation = enablePunctuation;
    }

    public Boolean getEnableItn() {
        return enableItn;
    }

    public boolean getEnableItnOrDefault(boolean defaultValue) {
        return enableItn != null ? enableItn : defaultValue;
    }

    public void setEnableItn(Boolean enableItn) {
        this.enableItn = enableItn;
    }

    public Integer getVadSilenceTime() {
        return vadSilenceTime;
    }

    public int getVadSilenceTimeOrDefault(int defaultValue) {
        return vadSilenceTime != null ? vadSilenceTime : defaultValue;
    }

    public void setVadSilenceTime(Integer vadSilenceTime) {
        this.vadSilenceTime = vadSilenceTime;
    }

    public Boolean getEnableSpeakerDiarization() {
        return enableSpeakerDiarization;
    }

    public boolean getEnableSpeakerDiarizationOrDefault(boolean defaultValue) {
        return enableSpeakerDiarization != null ? enableSpeakerDiarization : defaultValue;
    }

    public void setEnableSpeakerDiarization(Boolean enableSpeakerDiarization) {
        this.enableSpeakerDiarization = enableSpeakerDiarization;
    }

    @Override
    public String toString() {
        return "SpeechToTextOptions{" +
            "format='" + format + '\'' +
            ", sampleRate=" + sampleRate +
            ", enableIntermediateResult=" + enableIntermediateResult +
            ", enablePunctuation=" + enablePunctuation +
            ", enableItn=" + enableItn +
            ", vadSilenceTime=" + vadSilenceTime +
            ", metadataMap=" + metadataMap +
            '}';
    }
}
