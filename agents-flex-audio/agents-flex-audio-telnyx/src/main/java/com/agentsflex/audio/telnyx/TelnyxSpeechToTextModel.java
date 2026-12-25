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

import com.agentsflex.core.audio.stt.AudioFormatUtil;
import com.agentsflex.core.audio.stt.SpeechToTextModel;
import com.agentsflex.core.audio.stt.SpeechToTextRequest;
import com.agentsflex.core.audio.stt.SpeechToTextResponse;
import com.agentsflex.core.audio.stt.SpeechToTextSegment;
import com.agentsflex.core.model.client.OkHttpClientUtil;
import com.agentsflex.core.util.StringUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

import java.io.IOException;

/**
 * Telnyx speech-to-text over the OpenAI-compatible transcription endpoint.
 *
 * <p>The model and an optional language can be set per request through the {@code model} and {@code language}
 * entries of the options metadata.</p>
 */
public class TelnyxSpeechToTextModel implements SpeechToTextModel {

    private TelnyxSpeechToTextConfig config;
    private OkHttpClient okHttpClient;

    public TelnyxSpeechToTextModel(TelnyxSpeechToTextConfig config) {
        this.config = config;
        this.okHttpClient = OkHttpClientUtil.buildDefaultClient();
    }

    public TelnyxSpeechToTextConfig getConfig() {
        return config;
    }

    public void setConfig(TelnyxSpeechToTextConfig config) {
        this.config = config;
    }

    public OkHttpClient getOkHttpClient() {
        return okHttpClient;
    }

    public void setOkHttpClient(OkHttpClient okHttpClient) {
        this.okHttpClient = okHttpClient;
    }

    @Override
    public SpeechToTextResponse stt(SpeechToTextRequest request) {
        if (StringUtil.noText(config.getApiKey())) {
            throw new IllegalArgumentException("apiKey is empty in TelnyxSpeechToTextConfig.");
        }

        Request httpRequest = new Request.Builder()
            .url(config.getEndpoint() + "/ai/audio/transcriptions")
            .addHeader("Authorization", "Bearer " + config.getApiKey())
            .post(requestBody(request))
            .build();

        SpeechToTextResponse response = new SpeechToTextResponse();
        try (Response httpResponse = okHttpClient.newCall(httpRequest).execute()) {
            ResponseBody body = httpResponse.body();
            String content = body == null ? "" : body.string();
            if (!httpResponse.isSuccessful()) {
                response.setSuccess(false);
                response.setMessage("HTTP " + httpResponse.code() + ": " + content);
                return response;
            }
            parse(content, response);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return response;
    }

    private RequestBody requestBody(SpeechToTextRequest request) {
        MultipartBody.Builder builder = new MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("model", request.getOptions().getMetadata("model", String.class, config.getModel()))
            .addFormDataPart("response_format", "verbose_json");

        String language = request.getOptions().getMetadata("language", String.class, null);
        if (StringUtil.hasText(language)) {
            builder.addFormDataPart("language", language);
        }

        // A URL can be fetched by Telnyx directly, so the audio is not downloaded here.
        if (request.getAudioFile() == null && StringUtil.hasText(request.getAudioUrl())) {
            builder.addFormDataPart("file_url", request.getAudioUrl());
        } else {
            byte[] audio = request.getAudioBytes();
            String format = request.getOptions().getFormat();
            if (StringUtil.noText(format)) {
                format = request.guessAudioFormat();
            }
            if (StringUtil.noText(format)) {
                format = AudioFormatUtil.guess(audio);
            }
            String fileName = "audio." + (StringUtil.hasText(format) ? format : "wav");
            builder.addFormDataPart("file", fileName,
                RequestBody.create(audio, MediaType.parse("application/octet-stream")));
        }
        return builder.build();
    }

    private static void parse(String content, SpeechToTextResponse response) {
        JSONObject json = JSON.parseObject(content);
        String text = json.getString("text");
        response.setResult(text);
        response.setTranscript(text);
        response.putMetadataIfPresent("duration", json.getDouble("duration"));

        JSONArray segments = json.getJSONArray("segments");
        if (segments == null) {
            return;
        }
        for (int i = 0; i < segments.size(); i++) {
            JSONObject item = segments.getJSONObject(i);
            SpeechToTextSegment segment = new SpeechToTextSegment(item.getString("text"));
            segment.setId(item.getString("id"));
            Long start = toMillis(item.getDouble("start"));
            Long end = toMillis(item.getDouble("end"));
            segment.setStartTimeMs(start);
            // Some models report an end of 0.0, which is left unset.
            if (end != null && start != null && end > start) {
                segment.setEndTimeMs(end);
            }
            response.addSegment(segment);
        }
    }

    private static Long toMillis(Double seconds) {
        return seconds == null ? null : Math.round(seconds * 1000);
    }
}
