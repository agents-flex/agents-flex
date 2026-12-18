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

import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 语音识别响应结构测试，检查片段列表、转写快照和兼容行为。
 */
public class SpeechToTextResponseTest {

    /**
    * 验证结构化片段能保存时间、说话人和置信度，且不会改写结果文本。
    */
    @Test
    public void storesStructuredSegmentsWithoutChangingTranscript() {
        SpeechToTextResponse response = SpeechToTextResponse.of("Hello world.");
        SpeechToTextSegment segment = new SpeechToTextSegment("Hello world.");
        segment.setId("segment-1");
        segment.setStartTimeMs(120L);
        segment.setEndTimeMs(840L);
        segment.setSpeakerId("speaker-1");
        segment.setConfidence(0.98);

        response.addSegment(segment);

        Assert.assertEquals("Hello world.", response.getResult());
        Assert.assertEquals(1, response.getSegments().size());
        Assert.assertEquals("segment-1", response.getSegments().get(0).getId());
        Assert.assertEquals(Long.valueOf(120L), response.getSegments().get(0).getStartTimeMs());
        Assert.assertEquals(Long.valueOf(840L), response.getSegments().get(0).getEndTimeMs());
        Assert.assertEquals("speaker-1", response.getSegments().get(0).getSpeakerId());
        Assert.assertEquals(Double.valueOf(0.98), response.getSegments().get(0).getConfidence());
    }

    /**
    * 验证片段列表采用复制语义、对外不可修改，并忽略空片段。
    */
    @Test
    public void copiesSegmentListAndIgnoresNullSegments() {
        SpeechToTextResponse response = new SpeechToTextResponse();
        List<SpeechToTextSegment> source = new ArrayList<>();
        SpeechToTextSegment segment = new SpeechToTextSegment("Hi");
        source.add(segment);

        response.setSegments(source);
        source.clear();
        response.addSegment(null);

        Assert.assertEquals(Arrays.asList(segment), response.getSegments());
        try {
            response.getSegments().clear();
            Assert.fail("Segment snapshot must be unmodifiable");
        } catch (UnsupportedOperationException expected) {
            // Expected.
        }
    }

    /**
    * 验证连续追加识别文本仍会拼接，并可作为转写回退值。
    */
    @Test
    public void preservesExistingAddResultConcatenationBehavior() {
        SpeechToTextResponse response = new SpeechToTextResponse();
        response.addResult("Hello ");
        response.addResult("world.");

        Assert.assertEquals("Hello world.", response.getResult());
        Assert.assertEquals("Hello world.", response.getTranscript());
    }

    /**
    * 验证本次事件文本与完整转写快照可以分别保存。
    */
    @Test
    public void distinguishesEventTextFromCompleteTranscriptSnapshot() {
        SpeechToTextResponse response = SpeechToTextResponse.of("new words");
        response.setTranscript("previous words, new words");

        Assert.assertEquals("new words", response.getResult());
        Assert.assertEquals("previous words, new words", response.getTranscript());
    }
}
