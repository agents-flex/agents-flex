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

/**
 * 火山引擎流式识别单元测试，验证实时协议参数和识别事件映射。
 */
public class VolcStreamingSpeechToTextModelTest {

    /**
     * 验证默认会话创建请求采用实时语音识别协议和默认参数。
     */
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

    /**
     * 验证会话创建请求会按识别选项设置说话人区分及相关参数。
     */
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

    /**
     * 验证服务端完成的说话人片段会映射为统一响应和元数据。
     */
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

    /**
     * 验证实时识别配置的默认值及非法参数校验。
     */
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

    /**
     * 验证缺少 API 密钥时初始化会明确失败。
     */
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

    /**
     * 验证流式识别会拒绝当前协议不支持的非 PCM 音频。
     */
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
