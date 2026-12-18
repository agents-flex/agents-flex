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

import com.agentsflex.core.audio.stt.SpeechToTextModel;
import com.agentsflex.core.audio.stt.SpeechToTextRequest;
import com.agentsflex.core.audio.stt.SpeechToTextResponse;
import com.agentsflex.core.audio.stt.SpeechToTextSegment;
import com.agentsflex.core.model.client.OkHttpClientUtil;
import com.agentsflex.core.util.Maps;
import com.agentsflex.core.util.StringUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import okhttp3.*;

import java.io.IOException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 文档：https://www.volcengine.com/docs/6561/1631584?lang=zh
 */
public class VolcSpeechToTextModel implements SpeechToTextModel {
    /**
     * 服务商认证信息和识别配置，供请求构造及会话初始化使用。
     */
    private VolcSpeechToTextConfig config;
    /**
     * 用于发送 HTTP 请求的 OkHttp 客户端，可由调用方替换。
     */
    private OkHttpClient okHttpClient;

    /**
     * 使用火山引擎配置创建非流式识别适配器，并初始化默认 HTTP 客户端。
     */
    public VolcSpeechToTextModel(VolcSpeechToTextConfig config) {
        this.config = config;
        this.okHttpClient = OkHttpClientUtil.buildDefaultClient();
    }

    /**
     * 返回当前服务商配置，供调用方检查或复用。
     */
    public VolcSpeechToTextConfig getConfig() {
        return config;
    }

    /**
     * 替换服务商配置，后续请求将使用传入的配置。
     */
    public void setConfig(VolcSpeechToTextConfig config) {
        this.config = config;
    }

    /**
     * 返回当前 HTTP 客户端。
     */
    public OkHttpClient getOkHttpClient() {
        return okHttpClient;
    }

    /**
     * 设置 HTTP 客户端，使后续请求使用调用方配置的网络客户端。
     */
    public void setOkHttpClient(OkHttpClient okHttpClient) {
        this.okHttpClient = okHttpClient;
    }

    /**
     * 执行一次非流式语音识别，并将服务商响应转换为统一响应结构。
     */
    @Override
    public SpeechToTextResponse stt(SpeechToTextRequest request) {

        String url = config.getUrl();
        Map<String, String> headers = new HashMap<>();
        headers.put("X-Api-Key", config.getApiKey());
        headers.put("X-Api-Resource-Id", "volc.bigasr.auc_turbo");
        headers.put("X-Api-Request-Id", UUID.randomUUID().toString());
        headers.put("X-Api-Sequence", "-1");


        Request.Builder builder = new Request.Builder().url(url);
        headers.forEach(builder::addHeader);

        Map<String, String> audioInfo = new HashMap<>(1);
        if (StringUtil.hasText(request.getAudioUrl())) {
            audioInfo.put("url", request.getAudioUrl());
        } else {
            audioInfo.put("data", request.getAudioBase64());
        }

        Maps maps = Maps.of("user", Maps.of("uid", UUID.randomUUID().toString()))
            .set("audio", audioInfo)
            .set("request", requestOptions(request.getOptions().getEnableSpeakerDiarizationOrDefault(false)));

        RequestBody body = RequestBody.create(maps.toJSON(), MediaType.parse("application/json"));
        Request okHttpRequest = builder.method("POST", body).build();

        SpeechToTextResponse response = new SpeechToTextResponse();
        try (Response response1 = okHttpClient.newCall(okHttpRequest).execute()) {
            String status = response1.header("X-Api-Status-Code");
            String message = response1.header("X-Api-Message");
            if (status == null || !status.equals("20000000")) {
                response.setSuccess(false);
                response.setMessage(message);
            } else {
                ResponseBody responseBody = response1.body();
                if (responseBody == null) {
                    throw new IOException("No response body.");
                }
                String bodyString = responseBody.string();
                JSONObject obj = JSON.parseObject(bodyString);
                JSONArray sentences = obj.getJSONObject("result").getJSONArray("utterances");
                java.util.List<Map<String, Object>> utterances = new java.util.ArrayList<>();

                for (int index = 0; index < sentences.size(); index++) {
                    Object sentence = sentences.get(index);
                    JSONObject json = (JSONObject) sentence;
                    String textString = json.getString("text");
                    response.addResult(textString);
                    SpeechToTextSegment segment = new SpeechToTextSegment(textString);
                    segment.setId(String.valueOf(index));
                    segment.setStartTimeMs(asLong(json.get("start_time")));
                    segment.setEndTimeMs(asLong(json.get("end_time")));
                    Map<String, Object> utterance = new HashMap<>();
                    utterance.put("text", textString);
                    utterance.put("startTime", json.get("start_time"));
                    utterance.put("endTime", json.get("end_time"));
                    String speakerId = speakerId(json);
                    utterance.put("speakerId", speakerId);
                    segment.setSpeakerId(speakerId);
                    response.addSegment(segment);
                    utterances.add(utterance);
                }
                response.setTranscript(response.getResult());
                response.putMetadata("utterances", utterances);
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        return response;
    }

    /**
     * 构造火山引擎非流式识别参数，并按需启用说话人信息和模型版本。
     */
    static Map<String, Object> requestOptions(boolean enableSpeakerDiarization) {
        Map<String, Object> options = new LinkedHashMap<>();
        options.put("model_name", "bigmodel");
        options.put("show_utterances", true);
        options.put("enable_speaker_info", enableSpeakerDiarization);
        if (enableSpeakerDiarization) {
            options.put("ssd_version", "300");
        }
        return options;
    }

    /**
     * 从结果主字段或扩展字段中读取火山引擎返回的说话人标识。
     */
    static String speakerId(JSONObject utterance) {
        String speakerId = utterance.getString("speaker_id");
        if (speakerId == null && utterance.getJSONObject("additions") != null) {
            speakerId = utterance.getJSONObject("additions").getString("speaker");
        }
        return speakerId;
    }

    /**
     * 将服务商返回的数值转换为 Long；值不是数字时返回空值，避免错误解释缺失时间。
     */
    private static Long asLong(Object value) {
        return value instanceof Number ? ((Number) value).longValue() : null;
    }


}
