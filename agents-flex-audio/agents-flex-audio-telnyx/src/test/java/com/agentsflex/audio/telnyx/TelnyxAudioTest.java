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
package com.agentsflex.audio.telnyx;

import com.agentsflex.core.audio.stt.SpeechToTextRequest;
import com.agentsflex.core.audio.stt.SpeechToTextResponse;
import com.agentsflex.core.audio.tts.TextToSpeechOptions;
import com.agentsflex.core.audio.tts.TextToSpeechRequest;
import com.agentsflex.core.audio.tts.TextToSpeechResponse;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.Request;
import okhttp3.ResponseBody;
import okio.Buffer;
import org.junit.Assert;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Offline tests: an interceptor answers the request, so no network or API key is used.
 */
public class TelnyxAudioTest {

    private final AtomicReference<Request> sent = new AtomicReference<>();

    private OkHttpClient client(int code, byte[] body) {
        return new OkHttpClient.Builder()
            .addInterceptor(chain -> {
                sent.set(chain.request());
                return new okhttp3.Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(code)
                    .message("test")
                    .body(ResponseBody.create(body, MediaType.parse("application/octet-stream")))
                    .build();
            })
            .build();
    }

    private String sentBody() throws IOException {
        Buffer buffer = new Buffer();
        sent.get().body().writeTo(buffer);
        return buffer.readUtf8();
    }

    private TelnyxTextToSpeechModel ttsModel(int code, byte[] body) {
        TelnyxTextToSpeechConfig config = new TelnyxTextToSpeechConfig();
        config.setApiKey("test-key");
        TelnyxTextToSpeechModel model = new TelnyxTextToSpeechModel(config);
        model.setOkHttpClient(client(code, body));
        return model;
    }

    private TelnyxSpeechToTextModel sttModel(int code, String body) {
        TelnyxSpeechToTextConfig config = new TelnyxSpeechToTextConfig();
        config.setApiKey("test-key");
        TelnyxSpeechToTextModel model = new TelnyxSpeechToTextModel(config);
        model.setOkHttpClient(client(code, body.getBytes()));
        return model;
    }

    @Test
    public void textToSpeechSendsDefaults() throws IOException {
        TextToSpeechResponse response = ttsModel(200, new byte[]{1, 2, 3}).tts(new TextToSpeechRequest("hello"));

        Assert.assertTrue(response.isSuccess());
        Assert.assertArrayEquals(new byte[]{1, 2, 3}, response.getResults().get(0));
        Assert.assertEquals("https://api.telnyx.com/v2/text-to-speech/speech", sent.get().url().toString());
        Assert.assertEquals("Bearer test-key", sent.get().header("Authorization"));

        JSONObject payload = JSON.parseObject(sentBody());
        Assert.assertEquals("hello", payload.getString("text"));
        Assert.assertEquals(new TelnyxTextToSpeechConfig().getVoice(), payload.getString("voice"));
        Assert.assertEquals("mp3", payload.getJSONObject("telnyx").getString("response_format"));
        Assert.assertEquals(1, payload.getJSONObject("telnyx").size());
    }

    @Test
    public void textToSpeechSendsOptions() throws IOException {
        TextToSpeechOptions options = new TextToSpeechOptions();
        options.setVoice("Telnyx.Ultra.other");
        options.setFormat("pcm");
        options.setSampleRate(16000);
        options.setSpeed(1.2);

        ttsModel(200, new byte[]{1}).tts(new TextToSpeechRequest("hello", options));

        JSONObject payload = JSON.parseObject(sentBody());
        Assert.assertEquals("Telnyx.Ultra.other", payload.getString("voice"));
        JSONObject params = payload.getJSONObject("telnyx");
        Assert.assertEquals("pcm", params.getString("response_format"));
        Assert.assertEquals(16000, params.getIntValue("sampling_rate"));
        Assert.assertEquals(1.2, params.getDoubleValue("voice_speed"), 0.0001);
    }

    @Test
    public void textToSpeechReportsHttpError() {
        TextToSpeechResponse response = ttsModel(401, "denied".getBytes()).tts(new TextToSpeechRequest("hello"));

        Assert.assertFalse(response.isSuccess());
        Assert.assertEquals("HTTP 401: denied", response.getMessage());
    }

    @Test
    public void speechToTextUploadsAudioAndMapsSegments() throws IOException {
        SpeechToTextRequest request = new SpeechToTextRequest();
        request.setAudioStream(new ByteArrayInputStream("RIFF0000WAVE".getBytes()));
        request.getOptions().putMetadata("language", "en");

        SpeechToTextResponse response = sttModel(200, "{\"text\":\"hi there\",\"duration\":1.5,"
            + "\"segments\":[{\"id\":0,\"start\":0.0,\"end\":1.25,\"text\":\"hi there\"}]}").stt(request);

        Assert.assertEquals("hi there", response.getTranscript());
        Assert.assertEquals(Double.valueOf(1.5), response.getMetadata("duration", Double.class, null));
        Assert.assertEquals("0", response.getSegments().get(0).getId());
        Assert.assertEquals(Long.valueOf(0), response.getSegments().get(0).getStartTimeMs());
        Assert.assertEquals(Long.valueOf(1250), response.getSegments().get(0).getEndTimeMs());

        Assert.assertEquals("https://api.telnyx.com/v2/ai/audio/transcriptions", sent.get().url().toString());
        String body = sentBody();
        Assert.assertTrue(body.contains("openai/whisper-large-v3-turbo"));
        Assert.assertTrue(body.contains("verbose_json"));
        Assert.assertTrue(body.contains("name=\"language\""));
        Assert.assertTrue(body.contains("filename=\"audio.wav\""));
    }

    @Test
    public void speechToTextPassesAudioUrlAndModel() throws IOException {
        SpeechToTextRequest request = new SpeechToTextRequest();
        request.setAudioUrl("https://example.com/a.mp3");
        request.getOptions().putMetadata("model", "distil-whisper/distil-large-v2");

        SpeechToTextResponse response = sttModel(200,
            "{\"text\":\"hi\",\"segments\":[{\"id\":0,\"start\":0.0,\"end\":0.0,\"text\":\"hi\"}]}").stt(request);

        Assert.assertNull(response.getSegments().get(0).getEndTimeMs());
        String body = sentBody();
        Assert.assertTrue(body.contains("name=\"file_url\""));
        Assert.assertTrue(body.contains("distil-whisper/distil-large-v2"));
        Assert.assertFalse(body.contains("filename="));
    }

    @Test
    public void speechToTextReportsHttpError() {
        SpeechToTextRequest request = new SpeechToTextRequest();
        request.setAudioStream(new ByteArrayInputStream(new byte[]{1}));

        SpeechToTextResponse response = sttModel(429, "slow down").stt(request);

        Assert.assertFalse(response.isSuccess());
        Assert.assertEquals("HTTP 429: slow down", response.getMessage());
    }
}
