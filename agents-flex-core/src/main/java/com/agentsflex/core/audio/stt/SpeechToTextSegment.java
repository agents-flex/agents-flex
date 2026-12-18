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

/**
 * 结构化语音识别片段，包含识别文本以及可选的时间、说话人和置信度信息。
 */
public class SpeechToTextSegment extends Metadata {

    /**
     * 识别片段标识，可用于关联服务商返回的片段编号。
     */
    private String id;
    /**
     * 该识别片段对应的文本内容。
     */
    private String text;
    /**
     * 片段在音频中的起始时间，单位为毫秒，服务商未提供时为空。
     */
    private Long startTimeMs;
    /**
     * 片段在音频中的结束时间，单位为毫秒，服务商未提供时为空。
     */
    private Long endTimeMs;
    /**
     * 服务商分配的说话人标识，未启用或不可用时为空。
     */
    private String speakerId;
    /**
     * 服务商提供的识别置信度，未提供时为空。
     */
    private Double confidence;

    /**
     * 创建一个尚未设置字段的识别片段。
     */
    public SpeechToTextSegment() {
    }

    /**
     * 创建一个识别片段，并设置其识别文本。
     *
     * @param text 片段对应的识别文本
     */
    public SpeechToTextSegment(String text) {
        this.text = text;
    }

    /**
     * 返回识别片段标识。
     */
    public String getId() {
        return id;
    }

    /**
     * 设置识别片段标识。
     */
    public void setId(String id) {
        this.id = id;
    }

    /**
     * 返回识别片段文本。
     */
    public String getText() {
        return text;
    }

    /**
     * 设置识别片段文本。
     */
    public void setText(String text) {
        this.text = text;
    }

    /**
     * 返回片段起始时间，单位为毫秒。
     */
    public Long getStartTimeMs() {
        return startTimeMs;
    }

    /**
     * 设置片段起始时间，单位为毫秒。
     */
    public void setStartTimeMs(Long startTimeMs) {
        this.startTimeMs = startTimeMs;
    }

    /**
     * 返回片段结束时间，单位为毫秒。
     */
    public Long getEndTimeMs() {
        return endTimeMs;
    }

    /**
     * 设置片段结束时间，单位为毫秒。
     */
    public void setEndTimeMs(Long endTimeMs) {
        this.endTimeMs = endTimeMs;
    }

    /**
     * 返回服务商提供的说话人标识。
     */
    public String getSpeakerId() {
        return speakerId;
    }

    /**
     * 设置服务商提供的说话人标识。
     */
    public void setSpeakerId(String speakerId) {
        this.speakerId = speakerId;
    }

    /**
     * 返回服务商提供的识别置信度。
     */
    public Double getConfidence() {
        return confidence;
    }

    /**
     * 设置服务商提供的识别置信度。
     */
    public void setConfidence(Double confidence) {
        this.confidence = confidence;
    }
}
