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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 统一语音识别响应，承载结果文本、完整转写、结构化片段及服务商元数据。
 */
public class SpeechToTextResponse extends Metadata {

    /**
     * 本次识别是否成功，失败时可结合 message 查看原因。
     */
    private boolean success = true;
    /**
     * 识别失败说明，通常由服务商响应提供。
     */
    private String message;
    /**
     * 当前识别事件携带的文本，流式响应中通常只表示本次更新内容。
     */
    private String result;
    /**
     * 完整转写文本快照，未单独设置时回退为 result。
     */
    private String transcript;
    /**
     * 结构化识别片段列表，保存分段文本及可选时间、说话人等信息。
     */
    private List<SpeechToTextSegment> segments = new ArrayList<>();
    /**
     * 当前响应的结果类型，用于区分中间结果和最终结果。
     */
    private SpeechToTextResultType resultType = SpeechToTextResultType.FINAL;

    /**
     * 创建识别响应，并将给定文本设置为当前结果。
     */
    public static SpeechToTextResponse of(String result) {
        SpeechToTextResponse response = new SpeechToTextResponse();
        response.setResult(result);
        return response;
    }

    /**
     * 返回本次识别是否成功。
     */
    public boolean isSuccess() {
        return success;
    }

    /**
     * 设置本次识别的成功状态。
     */
    public void setSuccess(boolean success) {
        this.success = success;
    }

    /**
     * 返回识别说明信息。
     */
    public String getMessage() {
        return message;
    }

    /**
     * 设置识别说明信息，通常用于描述服务商返回的错误。
     */
    public void setMessage(String message) {
        this.message = message;
    }

    /**
     * 返回当前识别事件的文本。
     */
    public String getResult() {
        return result;
    }

    /**
     * 设置当前识别事件的文本。
     */
    public void setResult(String result) {
        this.result = result;
    }

    /**
     * 返回完整转写快照；未提供快照时回退到当前结果文本。
     *
     * @return 完整转写文本或当前结果文本
     */
    public String getTranscript() {
        return transcript != null ? transcript : result;
    }

    /**
     * 设置完整转写快照，用于区分事件文本和累计文本。
     */
    public void setTranscript(String transcript) {
        this.transcript = transcript;
    }

    /**
     * 返回结构化识别片段的不可修改副本。
     *
     * @return 片段列表的不可修改快照
     */
    public List<SpeechToTextSegment> getSegments() {
        // 返回副本的只读视图，防止调用方修改响应内部保存的片段集合。
        return Collections.unmodifiableList(new ArrayList<>(segments));
    }

    /**
     * 替换结构化识别片段列表，并复制传入集合。
     *
     * @param segments 片段列表；传入 {@code null} 时清空现有列表
     */
    public void setSegments(List<SpeechToTextSegment> segments) {
        // 复制传入列表，避免外部后续修改源列表时影响响应对象。
        this.segments = segments == null ? new ArrayList<>() : new ArrayList<>(segments);
    }

    /**
     * 向响应中追加一个非空结构化识别片段。
     *
     * @param segment 待追加的识别片段
     */
    public void addSegment(SpeechToTextSegment segment) {
        if (segment != null) {
            segments.add(segment);
        }
    }

    /**
     * 返回当前响应的识别结果类型。
     */
    public SpeechToTextResultType getResultType() {
        return resultType;
    }

    /**
     * 设置当前响应为中间结果或最终结果。
     */
    public void setResultType(SpeechToTextResultType resultType) {
        this.resultType = resultType;
    }

    /**
     * 仅在值非空时写入服务商元数据。
     *
     * @param key   元数据键
     * @param value 元数据值；为 {@code null} 时忽略
     */
    public void putMetadataIfPresent(String key, Object value) {
        if (value != null) {
            putMetadata(key, value);
        }
    }

    /**
     * 将新识别文本追加到已有结果之后，保留累计文本行为。
     */
    public void addResult(String result) {
        if (this.result == null) {
            this.result = result;
        } else {
            this.result = this.result + result;
        }
    }

    /**
     * 生成包含当前对象主要状态的字符串表示，便于日志记录和问题排查。
     */
    @Override
    public String toString() {
        return "SpeechToTextResponse{" +
            "success=" + success +
            ", message='" + message + '\'' +
            ", result='" + result + '\'' +
            ", transcript='" + transcript + '\'' +
            ", segments=" + segments +
            ", resultType=" + resultType +
            ", metadataMap=" + metadataMap +
            '}';
    }
}
