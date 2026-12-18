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

/**
 * 语音识别参数集合，描述音频格式、识别行为及可选说话人区分设置。
 */
public class SpeechToTextOptions extends Metadata {

    /**
     * 输入音频格式，例如 mp3 或 wav；为空时由适配器使用服务商默认值。
     */
    private String format;
    /**
     * 音频采样率，单位为赫兹。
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
     * 是否请求服务商识别匿名说话人轮次，实际效果取决于服务商是否支持说话人区分。
     */
    private Boolean enableSpeakerDiarization;

    /**
     * 创建一组未显式设置的识别选项，由具体服务适配器在使用时采用默认值。
     */
    public SpeechToTextOptions() {
    }

    /**
     * 返回配置的输入音频格式，未显式设置时为空。
     */
    public String getFormat() {
        return format;
    }

    /**
     * 返回输入格式；格式为空白时采用调用方提供的默认值。
     */
    public String getFormatOrDefault(String defaultValue) {
        return StringUtil.hasText(format) ? format : defaultValue;
    }

    /**
     * 设置输入音频格式，支持范围由服务商决定。
     */
    public void setFormat(String format) {
        this.format = format;
    }

    /**
     * 返回配置的采样率，未显式设置时为空。
     */
    public Integer getSampleRate() {
        return sampleRate;
    }

    /**
     * 返回输入采样率，未设置时采用调用方提供的默认值。
     */
    public int getSampleRateOrDefault(int defaultValue) {
        return sampleRate != null ? sampleRate : defaultValue;
    }

    /**
     * 设置输入音频采样率，单位为赫兹。
     */
    public void setSampleRate(Integer sampleRate) {
        this.sampleRate = sampleRate;
    }

    /**
     * 返回中间结果开关的显式配置值。
     */
    public Boolean getEnableIntermediateResult() {
        return enableIntermediateResult;
    }

    /**
     * 返回中间结果开关，未设置时采用给定默认值。
     */
    public boolean getEnableIntermediateResultOrDefault(boolean defaultValue) {
        return enableIntermediateResult != null ? enableIntermediateResult : defaultValue;
    }

    /**
     * 设置是否接收识别过程中的临时文本。
     */
    public void setEnableIntermediateResult(Boolean enableIntermediateResult) {
        this.enableIntermediateResult = enableIntermediateResult;
    }

    /**
     * 返回标点输出开关的显式配置值。
     */
    public Boolean getEnablePunctuation() {
        return enablePunctuation;
    }

    /**
     * 返回标点输出开关，未设置时采用给定默认值。
     */
    public boolean getEnablePunctuationOrDefault(boolean defaultValue) {
        return enablePunctuation != null ? enablePunctuation : defaultValue;
    }

    /**
     * 设置是否请求服务商输出标点。
     */
    public void setEnablePunctuation(Boolean enablePunctuation) {
        this.enablePunctuation = enablePunctuation;
    }

    /**
     * 返回逆文本规范化开关的显式配置值。
     */
    public Boolean getEnableItn() {
        return enableItn;
    }

    /**
     * 返回逆文本规范化开关，未设置时采用给定默认值。
     */
    public boolean getEnableItnOrDefault(boolean defaultValue) {
        return enableItn != null ? enableItn : defaultValue;
    }

    /**
     * 设置是否启用逆文本规范化。
     */
    public void setEnableItn(Boolean enableItn) {
        this.enableItn = enableItn;
    }

    /**
     * 返回配置的静音判停时长，未设置时为空。
     */
    public Integer getVadSilenceTime() {
        return vadSilenceTime;
    }

    /**
     * 返回静音判停时长，未设置时采用给定默认值。
     */
    public int getVadSilenceTimeOrDefault(int defaultValue) {
        return vadSilenceTime != null ? vadSilenceTime : defaultValue;
    }

    /**
     * 设置静音判停时长，单位为毫秒。
     */
    public void setVadSilenceTime(Integer vadSilenceTime) {
        this.vadSilenceTime = vadSilenceTime;
    }

    /**
     * 返回说话人区分开关的显式配置值。
     */
    public Boolean getEnableSpeakerDiarization() {
        return enableSpeakerDiarization;
    }

    /**
     * 返回说话人区分开关，未设置时采用给定默认值。
     */
    public boolean getEnableSpeakerDiarizationOrDefault(boolean defaultValue) {
        return enableSpeakerDiarization != null ? enableSpeakerDiarization : defaultValue;
    }

    /**
     * 设置是否请求服务商区分不同说话人。
     */
    public void setEnableSpeakerDiarization(Boolean enableSpeakerDiarization) {
        this.enableSpeakerDiarization = enableSpeakerDiarization;
    }

    /**
     * 生成包含当前对象主要状态的字符串表示，便于日志记录和问题排查。
     */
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
