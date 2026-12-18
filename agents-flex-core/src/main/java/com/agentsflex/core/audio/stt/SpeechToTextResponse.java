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

public class SpeechToTextResponse extends Metadata {

    private boolean success = true;
    private String message;
    private String result;
    private String transcript;
    private List<SpeechToTextSegment> segments = new ArrayList<>();
    private SpeechToTextResultType resultType = SpeechToTextResultType.FINAL;

    public static SpeechToTextResponse of(String result) {
        SpeechToTextResponse response = new SpeechToTextResponse();
        response.setResult(result);
        return response;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }

    /**
     * Returns the complete transcript snapshot when provided, otherwise the result text.
     *
     * @return the transcript text
     */
    public String getTranscript() {
        return transcript != null ? transcript : result;
    }

    public void setTranscript(String transcript) {
        this.transcript = transcript;
    }

    /**
     * Returns the structured recognition segments.
     *
     * @return an unmodifiable snapshot of the segments
     */
    public List<SpeechToTextSegment> getSegments() {
        return Collections.unmodifiableList(new ArrayList<>(segments));
    }

    /**
     * Replaces the structured recognition segments.
     *
     * @param segments the segments, or {@code null} to clear them
     */
    public void setSegments(List<SpeechToTextSegment> segments) {
        this.segments = segments == null ? new ArrayList<>() : new ArrayList<>(segments);
    }

    /**
     * Adds one structured recognition segment.
     *
     * @param segment the segment to add
     */
    public void addSegment(SpeechToTextSegment segment) {
        if (segment != null) {
            segments.add(segment);
        }
    }

    public SpeechToTextResultType getResultType() {
        return resultType;
    }

    public void setResultType(SpeechToTextResultType resultType) {
        this.resultType = resultType;
    }

    /**
     * Adds optional provider metadata when its value is available.
     *
     * @param key the metadata key
     * @param value the metadata value, ignored when {@code null}
     */
    public void putMetadataIfPresent(String key, Object value) {
        if (value != null) {
            putMetadata(key, value);
        }
    }

    public void addResult(String result) {
        if (this.result == null) {
            this.result = result;
        } else {
            this.result = this.result + result;
        }
    }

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
