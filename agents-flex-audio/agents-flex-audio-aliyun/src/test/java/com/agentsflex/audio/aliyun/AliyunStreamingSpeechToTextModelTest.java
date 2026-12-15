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
package com.agentsflex.audio.aliyun;

import com.alibaba.nls.client.protocol.InputFormatEnum;
import com.alibaba.nls.client.protocol.SampleRateEnum;
import org.junit.Assert;
import org.junit.Test;

public class AliyunStreamingSpeechToTextModelTest {

    @Test
    public void testToWebSocketUrl() {
        Assert.assertEquals("wss://nls-gateway-cn-shanghai.aliyuncs.com/ws/v1",
            AliyunStreamingSpeechToTextModel.toWebSocketUrl("https://nls-gateway-cn-shanghai.aliyuncs.com"));
        Assert.assertEquals("wss://nls-gateway-cn-shanghai.aliyuncs.com/ws/v1",
            AliyunStreamingSpeechToTextModel.toWebSocketUrl("https://nls-gateway-cn-shanghai.aliyuncs.com/"));
        Assert.assertEquals("wss://nls-gateway-cn-shanghai.aliyuncs.com/ws/v1",
            AliyunStreamingSpeechToTextModel.toWebSocketUrl("https://nls-gateway-cn-shanghai.aliyuncs.com/ws/v1"));
        Assert.assertEquals("ws://127.0.0.1:8080/ws/v1",
            AliyunStreamingSpeechToTextModel.toWebSocketUrl("http://127.0.0.1:8080"));
        Assert.assertEquals("wss://nls-gateway.cn-shanghai.aliyuncs.com/ws/v1",
            AliyunStreamingSpeechToTextModel.toWebSocketUrl(null));
    }

    @Test
    public void testToInputFormat() {
        Assert.assertEquals(InputFormatEnum.PCM, AliyunStreamingSpeechToTextModel.toInputFormat("pcm"));
        Assert.assertEquals(InputFormatEnum.PCM, AliyunStreamingSpeechToTextModel.toInputFormat("PCM"));
        Assert.assertEquals(InputFormatEnum.OPUS, AliyunStreamingSpeechToTextModel.toInputFormat("opus"));
        Assert.assertEquals(InputFormatEnum.WAV, AliyunStreamingSpeechToTextModel.toInputFormat("wav"));
        try {
            AliyunStreamingSpeechToTextModel.toInputFormat("mp3");
            Assert.fail("unsupported format should throw");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    @Test
    public void testToSampleRate() {
        Assert.assertEquals(SampleRateEnum.SAMPLE_RATE_8K, AliyunStreamingSpeechToTextModel.toSampleRate(8000));
        Assert.assertEquals(SampleRateEnum.SAMPLE_RATE_16K, AliyunStreamingSpeechToTextModel.toSampleRate(16000));
        Assert.assertEquals(SampleRateEnum.SAMPLE_RATE_24K, AliyunStreamingSpeechToTextModel.toSampleRate(24000));
        Assert.assertEquals(SampleRateEnum.SAMPLE_RATE_48K, AliyunStreamingSpeechToTextModel.toSampleRate(48000));
        try {
            AliyunStreamingSpeechToTextModel.toSampleRate(44100);
            Assert.fail("unsupported sample rate should throw");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }
}
