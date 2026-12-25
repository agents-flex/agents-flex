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

import com.agentsflex.core.audio.tts.TextToSpeechModel;
import com.agentsflex.core.audio.tts.TextToSpeechOptions;
import com.agentsflex.core.audio.tts.TextToSpeechRequest;
import com.agentsflex.core.audio.tts.TextToSpeechResponse;
import com.agentsflex.core.model.client.OkHttpClientUtil;
import com.agentsflex.core.util.Maps;
import com.agentsflex.core.util.StringUtil;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

import java.io.IOException;

/**
 * Telnyx text-to-speech over REST.
 *
 * <p>The requested format defaults to mp3. Which other formats and sample rates apply depends on the voice model:
 * Ultra voices return mp3 or raw pcm.</p>
 */
public class TelnyxTextToSpeechModel implements TextToSpeechModel {

    private TelnyxTextToSpeechConfig config;
    private OkHttpClient okHttpClient;

    public TelnyxTextToSpeechModel(TelnyxTextToSpeechConfig config) {
        this.config = config;
        this.okHttpClient = OkHttpClientUtil.buildDefaultClient();
    }

    public TelnyxTextToSpeechConfig getConfig() {
        return config;
    }

    public void setConfig(TelnyxTextToSpeechConfig config) {
        this.config = config;
    }

    public OkHttpClient getOkHttpClient() {
        return okHttpClient;
    }

    public void setOkHttpClient(OkHttpClient okHttpClient) {
        this.okHttpClient = okHttpClient;
    }

    @Override
    public TextToSpeechResponse tts(TextToSpeechRequest request) {
        if (StringUtil.noText(config.getApiKey())) {
            throw new IllegalArgumentException("apiKey is empty in TelnyxTextToSpeechConfig.");
        }

        TextToSpeechOptions options = request.getOptions();
        Maps params = Maps.of("response_format", options.getFormatOrDefault("mp3"))
            .setIfNotNull("sampling_rate", options.getSampleRate())
            .setIfNotNull("voice_speed", options.getSpeed());
        Maps payload = Maps.of("text", request.getText())
            .set("voice", options.getVoiceOrDefault(config.getVoice()))
            .set("telnyx", params);

        Request httpRequest = new Request.Builder()
            .url(config.getEndpoint() + "/text-to-speech/speech")
            .addHeader("Authorization", "Bearer " + config.getApiKey())
            .post(RequestBody.create(payload.toJSON(), MediaType.parse("application/json")))
            .build();

        TextToSpeechResponse response = new TextToSpeechResponse();
        try (Response httpResponse = okHttpClient.newCall(httpRequest).execute()) {
            ResponseBody body = httpResponse.body();
            if (!httpResponse.isSuccessful() || body == null) {
                response.setSuccess(false);
                response.setMessage("HTTP " + httpResponse.code() + ": " + (body == null ? "" : body.string()));
                return response;
            }
            response.addResult(body.bytes());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return response;
    }
}
