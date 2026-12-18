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

import com.agentsflex.core.audio.stt.SpeechToTextModel;
import com.agentsflex.core.audio.stt.SpeechToTextRequest;
import com.agentsflex.core.audio.stt.SpeechToTextResponse;
import com.agentsflex.core.audio.stt.SpeechToTextSegment;
import com.agentsflex.core.model.client.OkHttpClientUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import okhttp3.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * 阿里云非流式语音识别适配器，负责提交音频并将识别结果转换为统一响应。
 */
public class AliyunSpeechToTextModel implements SpeechToTextModel {
    /**
     * 本类日志记录器，用于输出识别请求或会话处理中的诊断信息。
     */
    private static final Logger log = LoggerFactory.getLogger(AliyunSpeechToTextModel.class);
    /**
     * 服务商认证信息和识别配置，供请求构造及会话初始化使用。
     */
    private AliyunSpeechToTextConfig config;
    /**
     * 用于发送 HTTP 请求的 OkHttp 客户端，可由调用方替换。
     */
    private OkHttpClient okHttpClient;

    /**
     * 使用阿里云配置创建非流式识别适配器，并初始化默认 HTTP 客户端。
     */
    public AliyunSpeechToTextModel(AliyunSpeechToTextConfig config) {
        this.config = config;
        this.okHttpClient = OkHttpClientUtil.buildDefaultClient();
    }
    /**
     * 返回当前服务商配置，供调用方检查或复用。
     */
    public AliyunSpeechToTextConfig getConfig() {
        return config;
    }
    /**
     * 替换服务商配置，后续请求将使用传入的配置。
     */
    public void setConfig(AliyunSpeechToTextConfig config) {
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

        String token = config.createToken();

        /**
         * 设置HTTPS REST POST请求
         * 1.使用http协议
         * 2.语音识别服务域名：nls-gateway-cn-shanghai.aliyuncs.com
         * 3.语音识别接口请求路径：/stream/v1/FlashRecognizer
         * 4.设置必须请求参数：appkey、token、format、sample_rate
         */
        String url = config.getEndpoint() + "/stream/v1/FlashRecognizer";
        url = url + "?appkey=" + config.getAppKey();
        url = url + "&token=" + token;
        url = url + "&format=" + request.getOptions().getFormatOrDefault("mp3").toUpperCase();

        Integer sampleRate = request.getOptions().getSampleRate();
        if (sampleRate == null) {
            sampleRate = 16000;
        }
        url = url + "&sample_rate=" + sampleRate;

        /**
         * 设置HTTPS头部字段
         * 1.Content-Type：application/octet-stream
         */
        Map<String, String> headers = new HashMap<>();
        headers.put("Content-Type", "application/octet-stream");


        Request.Builder builder = new Request.Builder().url(url);
        headers.forEach(builder::addHeader);

        RequestBody body = RequestBody.create(request.getAudioBytes());
        Request okHttpRequest = builder.method("POST", body).build();

        SpeechToTextResponse response = new SpeechToTextResponse();
        try (Response response1 = okHttpClient.newCall(okHttpRequest).execute()) {
            ResponseBody responseBody = response1.body();
            if (responseBody == null) {
                throw new IOException("No response body.");
            }
            String bodyString = responseBody.string();
            JSONObject obj = JSON.parseObject(bodyString);
            Integer status = obj.getInteger("status");
            String message = obj.getString("message");
            if (status == null || !status.equals(20000000)) {
                log.error("语音识别失败：{}", obj);
                response.setSuccess(false);
                response.setMessage(message);
            } else {
                JSONArray sentences = obj.getJSONObject("flash_result")
                    .getJSONArray("sentences");

                for (Object sentence : sentences) {
                    JSONObject json = (JSONObject) sentence;
                    String textString = json.getString("text");
                    // 同步维护累计文本和结构化句子信息，时间字段转换为统一的毫秒值。
                    response.addResult(textString);
                    SpeechToTextSegment segment = new SpeechToTextSegment(textString);
                    segment.setStartTimeMs(asLong(json.get("begin_time")));
                    segment.setEndTimeMs(asLong(json.get("end_time")));
                    segment.setSpeakerId(json.getString("speaker_id"));
                    segment.setConfidence(asDouble(json.get("confidence")));
                    response.addSegment(segment);
                }
                response.setTranscript(response.getResult());
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        return response;
    }
    /**
     * 将服务商返回的数值转换为 Long；值不是数字时返回空值，避免错误解释缺失时间。
     */
    private Long asLong(Object value) {
        return value instanceof Number ? ((Number) value).longValue() : null;
    }
    /**
     * 将服务商返回的数值转换为 Double；值不是数字时返回空值。
     */
    private Double asDouble(Object value) {
        return value instanceof Number ? ((Number) value).doubleValue() : null;
    }
}
