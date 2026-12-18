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
package com.agentsflex.audio.volc;

import com.agentsflex.core.audio.stt.SpeechToTextOptions;
import com.agentsflex.core.audio.stt.SpeechToTextResponse;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import org.junit.Assert;
import org.junit.Test;

public class VolcStreamingSpeechToTextModelTest {

    @Test
    public void testDefaultSessionCreateUsesRealtimeProtocol() {
        JSONObject request = VolcStreamingSpeechToTextModel.buildSessionCreate(new SpeechToTextOptions());

        Assert.assertEquals("session.create", request.getString("type"));
        Assert.assertEquals("transcription", request.getJSONObject("session").getString("type"));
        Assert.assertEquals("pcm", request.getJSONObject("session").getJSONObject("audio")
            .getJSONObject("input").getJSONObject("format").getString("type"));
        Assert.assertEquals(16000, request.getJSONObject("session").getJSONObject("audio")
            .getJSONObject("input").getJSONObject("format").getIntValue("rate"));
        Assert.assertEquals("seed-asr-realtime-2.0", request.getJSONObject("session").getJSONObject("audio")
            .getJSONObject("input").getJSONObject("transcription").getString("model"));
        Assert.assertEquals("high", request.getJSONObject("session").getJSONObject("audio")
            .getJSONObject("input").getJSONObject("transcription").getString("delay"));
        Assert.assertEquals("server_vad", request.getJSONObject("session").getJSONObject("audio")
            .getJSONObject("input").getJSONObject("turn_detection").getString("type"));
        Assert.assertTrue(request.getJSONObject("extension").getJSONObject("request").isEmpty());
    }

    @Test
    public void testSessionCreateEnablesSpeakerSeparationAndOptions() {
        SpeechToTextOptions options = new SpeechToTextOptions();
        options.setSampleRate(24000);
        options.setEnableSpeakerDiarization(true);
        options.setVadSilenceTime(600);
        options.putMetadata("modelName", "seed-asr-realtime-2.0");
        options.putMetadata("delay", "medium");

        JSONObject request = VolcStreamingSpeechToTextModel.buildSessionCreate(options);
        JSONObject input = request.getJSONObject("session").getJSONObject("audio").getJSONObject("input");

        Assert.assertEquals(24000, input.getJSONObject("format").getIntValue("rate"));
        Assert.assertEquals(600, input.getJSONObject("turn_detection").getIntValue("silence_duration_ms"));
        Assert.assertEquals(true, request.getJSONObject("extension").getJSONObject("request")
            .getBooleanValue("enable_speaker_info"));
    }

    @Test
    public void testCompletedSpeakerSegmentMapsToResponseMetadata() {
        JSONObject segment = JSON.parseObject("{\"text\":\"hello\",\"speaker\":\"2\","
            + "\"start_ms\":10,\"end_ms\":20}");

        SpeechToTextResponse response = VolcStreamingSpeechToTextModel.buildResponse("hello", "hello world",
            "item-1", segment);

        Assert.assertEquals("hello", response.getResult());
        Assert.assertEquals("hello world", response.getTranscript());
        Assert.assertEquals(1, response.getSegments().size());
        Assert.assertEquals("hello", response.getSegments().get(0).getText());
        Assert.assertEquals("2", response.getSegments().get(0).getSpeakerId());
        Assert.assertEquals(Long.valueOf(10L), response.getSegments().get(0).getStartTimeMs());
        Assert.assertEquals(Long.valueOf(20L), response.getSegments().get(0).getEndTimeMs());
        Assert.assertEquals(true, response.getMetadata("final"));
        Assert.assertEquals("hello world", response.getMetadata("fullText"));
        Assert.assertEquals("item-1", response.getMetadata("itemId"));
        Assert.assertEquals("2", response.getMetadata("speakerId"));
        Assert.assertEquals(10, ((Number) response.getMetadata("beginTime")).intValue());
        Assert.assertEquals(20, ((Number) response.getMetadata("endTime")).intValue());
    }

    @Test
    public void testConfigDefaultsAndValidation() {
        VolcStreamingSpeechToTextConfig config = new VolcStreamingSpeechToTextConfig();
        Assert.assertEquals("wss://openspeech.bytedance.com/api/v3/speech-to-text/realtime",
            config.getWebSocketUrl());
        Assert.assertEquals(10_000L, config.getConnectTimeoutMillis());

        try {
            config.setWebSocketUrl(" ");
            Assert.fail("empty webSocketUrl should throw");
        } catch (IllegalArgumentException expected) {
            // expected
        }
        try {
            config.setConnectTimeoutMillis(0L);
            Assert.fail("non-positive connectTimeoutMillis should throw");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    @Test
    public void testInitRequiresApiKey() throws Exception {
        VolcStreamingSpeechToTextConfig config = new VolcStreamingSpeechToTextConfig();
        VolcStreamingSpeechToTextModel model = new VolcStreamingSpeechToTextModel(config);
        try {
            model.init(new SpeechToTextOptions());
            Assert.fail("missing apiKey should throw");
        } catch (IllegalArgumentException expected) {
            Assert.assertTrue(expected.getMessage().contains("apiKey"));
        } finally {
            model.close();
        }
    }

    @Test
    public void testRejectsNonPcmStreamingInput() {
        SpeechToTextOptions options = new SpeechToTextOptions();
        options.setFormat("wav");
        try {
            VolcStreamingSpeechToTextModel.validateOptions(options);
            Assert.fail("non-PCM input should be rejected");
        } catch (IllegalArgumentException expected) {
            Assert.assertTrue(expected.getMessage().contains("PCM16LE"));
        }
    }
}
