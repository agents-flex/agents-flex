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

import com.agentsflex.audio.volc.protocol.CompressionBits;
import com.agentsflex.audio.volc.protocol.MsgType;
import com.agentsflex.audio.volc.protocol.MsgTypeFlagBits;
import com.agentsflex.audio.volc.protocol.SerializationBits;
import com.agentsflex.audio.volc.protocol.Message;
import com.agentsflex.core.audio.stt.SpeechToTextOptions;
import com.agentsflex.core.audio.stt.SpeechToTextResponse;
import com.alibaba.fastjson2.JSON;
import com.agentsflex.core.util.Maps;
import org.junit.Assert;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class VolcStreamingSpeechToTextModelTest {

    @Test
    public void testBuildRequestPayloadDefaults() {
        Maps payload = VolcStreamingSpeechToTextModel.buildRequestPayload(new SpeechToTextOptions(), "uid-1");
        Map user = (Map) payload.get("user");
        Map audio = (Map) payload.get("audio");
        Map request = (Map) payload.get("request");

        Assert.assertEquals("uid-1", user.get("uid"));
        Assert.assertEquals("pcm", audio.get("format"));
        Assert.assertEquals("raw", audio.get("codec"));
        Assert.assertEquals(16000, audio.get("rate"));
        Assert.assertEquals(16, audio.get("bits"));
        Assert.assertEquals(1, audio.get("channel"));
        Assert.assertNull(audio.get("language"));
        Assert.assertEquals("bigmodel", request.get("model_name"));
        Assert.assertEquals(true, request.get("enable_itn"));
        Assert.assertEquals(true, request.get("enable_punc"));
        Assert.assertEquals(false, request.get("enable_ddc"));
        Assert.assertEquals(false, request.get("enable_speaker_info"));
        Assert.assertEquals(true, request.get("show_utterances"));
        Assert.assertEquals(false, request.get("enable_nonstream"));
        Assert.assertEquals("single", request.get("result_type"));
    }

    @Test
    public void testBuildRequestPayloadWithOptions() {
        SpeechToTextOptions options = new SpeechToTextOptions();
        options.setFormat("PCM");
        options.setSampleRate(16000);
        options.setEnablePunctuation(false);
        options.setEnableItn(false);
        options.setEnableSpeakerDiarization(true);
        options.putMetadata("language", "zh-CN");
        options.putMetadata("enableDdc", true);
        options.putMetadata("enableNonstream", true);
        options.putMetadata("resultType", "full");
        Map<String, Object> extra = new HashMap<>();
        extra.put("end_window_size", 800);
        options.putMetadata("requestParams", extra);

        Maps payload = VolcStreamingSpeechToTextModel.buildRequestPayload(options, "uid-2");
        Map audio = (Map) payload.get("audio");
        Map request = (Map) payload.get("request");

        Assert.assertEquals("pcm", audio.get("format"));
        Assert.assertEquals("zh-CN", audio.get("language"));
        Assert.assertEquals(false, request.get("enable_itn"));
        Assert.assertEquals(false, request.get("enable_punc"));
        Assert.assertEquals(true, request.get("enable_ddc"));
        Assert.assertEquals(true, request.get("enable_speaker_info"));
        Assert.assertEquals(true, request.get("enable_nonstream"));
        Assert.assertEquals("full", request.get("result_type"));
        Assert.assertEquals(800, request.get("end_window_size"));
    }

    @Test
    public void testSpeakerDiarizationRequestAndResponseMetadata() {
        SpeechToTextOptions options = new SpeechToTextOptions();
        options.setEnableSpeakerDiarization(true);
        Map request = (Map) VolcStreamingSpeechToTextModel.buildRequestPayload(options, "uid-speaker").get("request");
        Assert.assertEquals(true, request.get("enable_speaker_info"));

        SpeechToTextResponse response = VolcStreamingSpeechToTextModel.buildResponse("hello", "hello",
            JSON.parseObject("{\"text\":\"hello\",\"start_time\":10,\"end_time\":20,"
                + "\"speaker_id\":\"2\"}"), true);
        Assert.assertEquals("2", response.getMetadata("speakerId"));
        Assert.assertEquals(10L, response.getMetadata("beginTime"));
        Assert.assertEquals(20L, response.getMetadata("endTime"));
    }

    @Test
    public void testGzipRoundTrip() throws Exception {
        byte[] data = "hello agents-flex".getBytes(StandardCharsets.UTF_8);
        byte[] compressed = VolcStreamingSpeechToTextModel.gzip(data);
        Assert.assertTrue(compressed.length > 0);
        Assert.assertArrayEquals(data, VolcStreamingSpeechToTextModel.gunzip(compressed));

        byte[] empty = VolcStreamingSpeechToTextModel.gzip(new byte[0]);
        Assert.assertArrayEquals(new byte[0], VolcStreamingSpeechToTextModel.gunzip(empty));
    }

    @Test
    public void testMessageRoundTripWithSequence() throws Exception {
        byte[] payload = VolcStreamingSpeechToTextModel.gzip("{\"a\":1}".getBytes(StandardCharsets.UTF_8));
        Message message = new Message(MsgType.FULL_CLIENT_REQUEST, MsgTypeFlagBits.POSITIVE_SEQ);
        message.setSerialization(SerializationBits.JSON.getValue());
        message.setCompression(CompressionBits.Gzip.getValue());
        message.setSequence(1);
        message.setPayload(payload);

        byte[] bytes = message.marshal();
        Assert.assertEquals(0x11, bytes[0] & 0xFF);
        Assert.assertEquals(0x11, bytes[1] & 0xFF);
        Assert.assertEquals(0x11, bytes[2] & 0xFF);
        Assert.assertEquals(1, ByteBuffer.wrap(bytes, 4, 4).getInt());
        Assert.assertEquals(payload.length, ByteBuffer.wrap(bytes, 8, 4).getInt());

        Message parsed = Message.unmarshal(bytes);
        Assert.assertEquals(MsgType.FULL_CLIENT_REQUEST, parsed.getType());
        Assert.assertEquals(MsgTypeFlagBits.POSITIVE_SEQ, parsed.getFlag());
        Assert.assertEquals(SerializationBits.JSON.getValue(), parsed.getSerialization());
        Assert.assertEquals(CompressionBits.Gzip.getValue(), parsed.getCompression());
        Assert.assertEquals(1, parsed.getSequence());
        Assert.assertArrayEquals(payload, parsed.getPayload());
    }

    @Test
    public void testLastAudioPacketWithNegativeSequence() throws Exception {
        Message message = new Message(MsgType.AUDIO_ONLY_CLIENT, MsgTypeFlagBits.NEGATIVE_SEQ);
        message.setSerialization(SerializationBits.Raw.getValue());
        message.setCompression(CompressionBits.Gzip.getValue());
        message.setSequence(-5);
        message.setPayload(VolcStreamingSpeechToTextModel.gzip(new byte[]{1, 2, 3, 4}));

        byte[] bytes = message.marshal();
        Assert.assertEquals(0x23, bytes[1] & 0xFF);

        Message parsed = Message.unmarshal(bytes);
        Assert.assertEquals(MsgType.AUDIO_ONLY_CLIENT, parsed.getType());
        Assert.assertEquals(MsgTypeFlagBits.NEGATIVE_SEQ, parsed.getFlag());
        Assert.assertEquals(-5, parsed.getSequence());
        Assert.assertArrayEquals(new byte[]{1, 2, 3, 4},
            VolcStreamingSpeechToTextModel.gunzip(parsed.getPayload()));
    }

    @Test
    public void testEmptyPayloadStillWritesLength() throws Exception {
        Message message = new Message(MsgType.AUDIO_ONLY_CLIENT, MsgTypeFlagBits.LAST_NO_SEQ);
        message.setSerialization(SerializationBits.Raw.getValue());
        message.setCompression(CompressionBits.None_.getValue());
        message.setPayload(new byte[0]);

        byte[] bytes = message.marshal();
        Assert.assertEquals(8, bytes.length);
        Assert.assertEquals(0, ByteBuffer.wrap(bytes, 4, 4).getInt());

        Message parsed = Message.unmarshal(bytes);
        Assert.assertEquals(MsgTypeFlagBits.LAST_NO_SEQ, parsed.getFlag());
        Assert.assertEquals(0, parsed.getPayload().length);
    }

    @Test
    public void testErrorMessageUnmarshal() throws Exception {
        byte[] errorMessage = "{\"error\":\"invalid audio\"}".getBytes(StandardCharsets.UTF_8);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(0x11);
        out.write(0xF0);
        out.write(0x00);
        out.write(0x00);
        out.write(ByteBuffer.allocate(4).putInt(45000001).array());
        out.write(ByteBuffer.allocate(4).putInt(errorMessage.length).array());
        out.write(errorMessage);

        Message parsed = Message.unmarshal(out.toByteArray());
        Assert.assertEquals(MsgType.ERROR, parsed.getType());
        Assert.assertEquals(MsgTypeFlagBits.NO_SEQ, parsed.getFlag());
        Assert.assertEquals(45000001, parsed.getErrorCode());
        Assert.assertArrayEquals(errorMessage, parsed.getPayload());
    }

    @Test
    public void testConfigDefaultsAndValidation() {
        VolcStreamingSpeechToTextConfig config = new VolcStreamingSpeechToTextConfig();
        Assert.assertEquals(VolcStreamingSpeechToTextConfig.DEFAULT_WEB_SOCKET_URL, config.getWebSocketUrl());
        Assert.assertEquals(VolcStreamingSpeechToTextConfig.DEFAULT_RESOURCE_ID, config.getResourceId());
        Assert.assertEquals(10_000L, config.getConnectTimeoutMillis());

        try {
            config.setResourceId("");
            Assert.fail("empty resourceId should throw");
        } catch (IllegalArgumentException expected) {
            // expected
        }
        try {
            config.setWebSocketUrl(" ");
            Assert.fail("empty webSocketUrl should throw");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    @Test
    public void testInitRequiresCredentials() throws Exception {
        VolcStreamingSpeechToTextConfig config = new VolcStreamingSpeechToTextConfig();
        VolcStreamingSpeechToTextModel model = new VolcStreamingSpeechToTextModel(config);
        try {
            model.init(new SpeechToTextOptions());
            Assert.fail("missing credentials should throw");
        } catch (IllegalArgumentException expected) {
            Assert.assertTrue(expected.getMessage().contains("apiKey"));
        } finally {
            model.close();
        }
    }
}
