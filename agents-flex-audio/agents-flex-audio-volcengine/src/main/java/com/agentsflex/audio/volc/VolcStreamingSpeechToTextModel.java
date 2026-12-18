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
import com.agentsflex.core.audio.stt.AbstractStreamingSpeechToTextModel;
import com.agentsflex.core.audio.stt.SpeechToTextOptions;
import com.agentsflex.core.audio.stt.SpeechToTextResponse;
import com.agentsflex.core.model.client.OkHttpClientUtil;
import com.agentsflex.core.util.Maps;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;
import okio.ByteString;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * 火山引擎大模型流式语音识别模型。
 * 文档：<a href="https://www.volcengine.com/docs/6561/1354869">...</a>
 */
public class VolcStreamingSpeechToTextModel extends AbstractStreamingSpeechToTextModel {

    private static final Logger log = LoggerFactory.getLogger(VolcStreamingSpeechToTextModel.class);

    private final VolcStreamingSpeechToTextConfig config;
    private final OkHttpClient okHttpClient;
    private final String connectId = UUID.randomUUID().toString();
    private final AtomicInteger sequence = new AtomicInteger(0);
    private final AtomicBoolean finished = new AtomicBoolean(false);
    private final Set<String> emittedFinalKeys = ConcurrentHashMap.newKeySet();

    private volatile WebSocket webSocket;
    private volatile CountDownLatch completeLatch;
    private volatile Throwable openError;
    private volatile boolean connected;
    private volatile String logId;
    private volatile String lastPartialText;
    private volatile String lastFinalText;

    public VolcStreamingSpeechToTextModel(VolcStreamingSpeechToTextConfig config) {
        this(config, null);
    }

    public VolcStreamingSpeechToTextModel(VolcStreamingSpeechToTextConfig config, OkHttpClient okHttpClient) {
        this.config = config;
        this.okHttpClient = okHttpClient != null ? okHttpClient : OkHttpClientUtil.buildDefaultClient();
    }

    public VolcStreamingSpeechToTextConfig getConfig() {
        return config;
    }

    public String getLogId() {
        return logId;
    }

    @Override
    public synchronized void init(SpeechToTextOptions options) {
        if (webSocket != null) {
            return;
        }
        if (!hasText(config.getApiKey()) && (!hasText(config.getAppKey()) || !hasText(config.getAccessKey()))) {
            throw new IllegalArgumentException("Volcengine streaming STT requires apiKey, or appKey with accessKey.");
        }

        this.options = options != null ? options : new SpeechToTextOptions();
        this.lastPartialText = null;
        this.lastFinalText = null;
        this.emittedFinalKeys.clear();

        final CountDownLatch oLatch = new CountDownLatch(1);
        final CountDownLatch cLatch = new CountDownLatch(1);
        this.completeLatch = cLatch;
        this.openError = null;
        this.connected = false;

        Request.Builder requestBuilder = new Request.Builder().url(config.getWebSocketUrl());
        Map<String, String> headers = buildHeaders();
        for (Map.Entry<String, String> entry : headers.entrySet()) {
            requestBuilder.addHeader(entry.getKey(), entry.getValue());
        }

        webSocket = okHttpClient.newWebSocket(requestBuilder.build(), new WebSocketListener() {
            @Override
            public void onOpen(WebSocket ws, Response response) {
                logId = response.header("X-Tt-Logid");
                log.debug("Volcengine ASR WebSocket connected, logId={}", logId);
                connected = true;
                oLatch.countDown();
            }

            @Override
            public void onMessage(WebSocket ws, String text) {
                log.warn("Received unexpected text message from Volcengine ASR: {}", text);
            }

            @Override
            public void onMessage(WebSocket ws, ByteString bytes) {
                handleBinaryMessage(bytes.toByteArray());
            }

            @Override
            public void onClosing(WebSocket ws, int code, String reason) {
                ws.close(1000, null);
            }

            @Override
            public void onClosed(WebSocket ws, int code, String reason) {
                if (isStarted()) {
                    fireOnComplete();
                }
                cLatch.countDown();
            }

            @Override
            public void onFailure(WebSocket ws, Throwable t, Response response) {
                openError = t;
                oLatch.countDown();
                if (isStarted()) {
                    fireOnError(t);
                    fireOnComplete();
                }
                cLatch.countDown();
            }
        });

        try {
            boolean opened = oLatch.await(config.getConnectTimeoutMillis(), TimeUnit.MILLISECONDS);
            if (!opened) {
                throw new RuntimeException("Timeout connecting to Volcengine ASR after "
                    + config.getConnectTimeoutMillis() + "ms");
            }
            if (!connected) {
                throw new RuntimeException("Failed to connect to Volcengine ASR", openError);
            }
            sendFullClientRequest();
            fireOnStart();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            fireOnError(e);
            closeSocketQuietly();
            throw new RuntimeException("Interrupted while connecting to Volcengine ASR", e);
        } catch (Exception e) {
            fireOnError(e);
            closeSocketQuietly();
            throw e instanceof RuntimeException ? (RuntimeException) e
                : new RuntimeException("Failed to start Volcengine streaming speech recognition", e);
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private Map<String, String> buildHeaders() {
        Map<String, String> headers = new LinkedHashMap<>();
        if (hasText(config.getApiKey())) {
            headers.put("X-Api-Key", config.getApiKey());
        }
        if (hasText(config.getAppKey())) {
            headers.put("X-Api-App-Key", config.getAppKey());
        }
        if (hasText(config.getAccessKey())) {
            headers.put("X-Api-Access-Key", config.getAccessKey());
        }
        headers.put("X-Api-Resource-Id", config.getResourceId());
        headers.put("X-Api-Request-Id", UUID.randomUUID().toString());
        headers.put("X-Api-Sequence", "-1");
        headers.put("X-Api-Connect-Id", connectId);
        return headers;
    }

    private void sendFullClientRequest() throws Exception {
        String uid = UUID.randomUUID().toString();
        Maps payload = buildRequestPayload(options, uid);
        Message message = new Message(MsgType.FULL_CLIENT_REQUEST, MsgTypeFlagBits.POSITIVE_SEQ);
        message.setSerialization(SerializationBits.JSON.getValue());
        message.setCompression(CompressionBits.Gzip.getValue());
        message.setSequence(sequence.incrementAndGet());
        message.setPayload(gzip(JSON.toJSONBytes(payload)));
        sendMessage(message);
    }

    static Maps buildRequestPayload(SpeechToTextOptions options, String uid) {
        if (options == null) {
            options = new SpeechToTextOptions();
        }

        Maps audio = Maps.of()
            .set("format", options.getFormatOrDefault("pcm").toLowerCase(Locale.ROOT))
            .set("codec", options.getMetadata("codec", String.class, "raw"))
            .set("rate", options.getSampleRateOrDefault(16000))
            .set("bits", 16)
            .set("channel", 1);
        Object language = options.getMetadata("language");
        if (language != null) {
            audio.set("language", String.valueOf(language));
        }

        Maps request = Maps.of()
            .set("model_name", options.getMetadata("modelName", String.class, "bigmodel"))
            .set("enable_itn", options.getEnableItnOrDefault(true))
            .set("enable_punc", options.getEnablePunctuationOrDefault(true))
            .set("enable_ddc", options.getMetadata("enableDdc", Boolean.class, false))
            .set("enable_speaker_info", options.getEnableSpeakerDiarizationOrDefault(false))
            .set("show_utterances", true)
            .set("enable_nonstream", options.getMetadata("enableNonstream", Boolean.class, false))
            // single: 每次只返回当前分句，便于映射为 partial / final 回调
            .set("result_type", options.getMetadata("resultType", String.class, "single"));

        Object extraRequestParams = options.getMetadata("requestParams");
        if (extraRequestParams instanceof Map) {
            //noinspection unchecked
            request.putAll((Map<String, Object>) extraRequestParams);
        }

        return Maps.of("user", Maps.of("uid", uid))
            .set("audio", audio)
            .set("request", request);
    }

    @Override
    public void sendAudio(byte[] audioData) {
        if (audioData == null || audioData.length == 0) {
            return;
        }
        ensureInitialized();
        try {
            int seq = sequence.incrementAndGet();
            Message message = new Message(MsgType.AUDIO_ONLY_CLIENT, MsgTypeFlagBits.POSITIVE_SEQ);
            message.setSerialization(SerializationBits.Raw.getValue());
            message.setCompression(CompressionBits.Gzip.getValue());
            message.setSequence(seq);
            message.setPayload(gzip(audioData));
            sendMessage(message);
        } catch (Exception e) {
            fireOnError(e);
            throw new RuntimeException("Failed to send audio to Volcengine ASR", e);
        }
    }

    private synchronized void ensureInitialized() {
        if (webSocket == null) {
            init(new SpeechToTextOptions());
        }
    }

    private void sendMessage(Message message) throws Exception {
        WebSocket ws = this.webSocket;
        if (ws == null) {
            throw new IllegalStateException("WebSocket not connected");
        }
        boolean success = ws.send(ByteString.of(message.marshal()));
        if (!success) {
            throw new IllegalStateException("Failed to send websocket message");
        }
    }

    @Override
    public void finish(long timeoutMillis) {
        if (!finished.compareAndSet(false, true)) {
            return;
        }
        WebSocket ws = this.webSocket;
        if (ws == null) {
            return;
        }

        RuntimeException error = null;
        try {
            // 最后一包：负序号 + 100ms 静音数据，触发服务端返回尾部结果和最终包
            int seq = sequence.incrementAndGet();
            int silenceBytes = Math.max(320, options.getSampleRateOrDefault(16000) / 5);
            Message message = new Message(MsgType.AUDIO_ONLY_CLIENT, MsgTypeFlagBits.NEGATIVE_SEQ);
            message.setSerialization(SerializationBits.Raw.getValue());
            message.setCompression(CompressionBits.Gzip.getValue());
            message.setSequence(-seq);
            message.setPayload(gzip(new byte[silenceBytes]));
            sendMessage(message);

            CountDownLatch latch = this.completeLatch;
            boolean completed = latch == null || latch.await(Math.max(0L, timeoutMillis), TimeUnit.MILLISECONDS);
            if (!completed) {
                error = new RuntimeException(
                    "Timeout waiting for Volcengine streaming speech recognition to complete");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            error = new RuntimeException("Interrupted while waiting for Volcengine streaming speech recognition", e);
        } catch (Exception e) {
            error = new RuntimeException("Failed to finish Volcengine streaming speech recognition", e);
        }

        if (error != null) {
            fireOnError(error);
            throw error;
        }
    }

    private void handleBinaryMessage(byte[] data) {
        try {
            Message message = Message.unmarshal(data);
            if (message.getCompression() == CompressionBits.Gzip.getValue()
                && message.getPayload() != null && message.getPayload().length > 0) {
                message.setPayload(gunzip(message.getPayload()));
            }
            handleMessage(message);
        } catch (Exception e) {
            fireOnError(e);
        }
    }

    private void handleMessage(Message message) {
        if (message.getType() == MsgType.ERROR) {
            String errorMessage = message.getPayload() != null
                ? new String(message.getPayload(), StandardCharsets.UTF_8) : "";
            fireOnError(new RuntimeException("Volcengine streaming speech recognition failed: code="
                + message.getErrorCode() + ", message=" + errorMessage + ", logId=" + logId));
            return;
        }
        if (message.getType() != MsgType.FULL_SERVER_RESPONSE) {
            return;
        }

        boolean lastPackage = message.getFlag() == MsgTypeFlagBits.NEGATIVE_SEQ
            || message.getFlag() == MsgTypeFlagBits.LAST_NO_SEQ;
        byte[] payload = message.getPayload();
        if (payload != null && payload.length > 0) {
            JSONObject json = JSON.parseObject(new String(payload, StandardCharsets.UTF_8));
            dispatchResult(json, lastPackage);
        }
        if (lastPackage) {
            fireOnComplete();
            CountDownLatch latch = this.completeLatch;
            if (latch != null) {
                latch.countDown();
            }
        }
    }

    private void dispatchResult(JSONObject json, boolean lastPackage) {
        if (json == null) {
            return;
        }
        JSONObject result = json.getJSONObject("result");
        if (result == null) {
            return;
        }
        String fullText = result.getString("text");
        JSONArray utterances = result.getJSONArray("utterances");
        boolean allowPartial = options.getEnableIntermediateResultOrDefault(true);
        boolean handled = false;

        if (utterances != null && !utterances.isEmpty()) {
            for (int i = 0; i < utterances.size(); i++) {
                JSONObject utterance = utterances.getJSONObject(i);
                if (utterance == null) {
                    continue;
                }
                String text = utterance.getString("text");
                if (text == null || text.trim().isEmpty()) {
                    continue;
                }
                handled = true;
                boolean definite = utterance.getBooleanValue("definite");
                if (definite) {
                    String key = text + "|" + utterance.getLongValue("start_time") + "|"
                        + utterance.getLongValue("end_time");
                    if (emittedFinalKeys.add(key)) {
                        lastFinalText = text;
                        fireOnResult(buildResponse(text, fullText, utterance, true));
                    }
                } else if (allowPartial) {
                    if (!text.equals(lastPartialText)) {
                        lastPartialText = text;
                        fireOnPartialResult(buildResponse(text, fullText, utterance, false));
                    }
                }
            }
        }

        if (!handled && fullText != null && !fullText.trim().isEmpty()) {
            if (lastPackage) {
                if (!fullText.equals(lastFinalText)) {
                    lastFinalText = fullText;
                    SpeechToTextResponse response = SpeechToTextResponse.of(fullText);
                    response.putMetadata("final", true);
                    response.putMetadata("fullText", fullText);
                    fireOnResult(response);
                }
            } else if (allowPartial && !fullText.equals(lastPartialText)) {
                lastPartialText = fullText;
                SpeechToTextResponse response = SpeechToTextResponse.of(fullText);
                response.putMetadata("final", false);
                response.putMetadata("fullText", fullText);
                fireOnPartialResult(response);
            }
        }
    }

    static SpeechToTextResponse buildResponse(String text, String fullText, JSONObject utterance, boolean definite) {
        SpeechToTextResponse response = new SpeechToTextResponse();
        response.setResult(text);
        response.putMetadata("final", definite);
        response.putMetadata("definite", definite);
        response.putMetadata("fullText", fullText);
        response.putMetadata("beginTime", utterance.getLong("start_time"));
        response.putMetadata("endTime", utterance.getLong("end_time"));
        String speakerId = speakerId(utterance);
        if (speakerId != null && !speakerId.isBlank()) {
            response.putMetadata("speakerId", speakerId);
        }
        return response;
    }

    static String speakerId(JSONObject utterance) {
        String speakerId = utterance.getString("speaker_id");
        if (speakerId == null && utterance.getJSONObject("additions") != null) {
            speakerId = utterance.getJSONObject("additions").getString("speaker");
        }
        return speakerId;
    }

    @Override
    public void close() throws IOException {
        finished.set(true);
        closeSocketQuietly();
        CountDownLatch latch = this.completeLatch;
        if (latch != null) {
            latch.countDown();
        }
    }

    private void closeSocketQuietly() {
        WebSocket ws = this.webSocket;
        this.webSocket = null;
        if (ws != null) {
            try {
                ws.close(1000, "normal closure");
            } catch (Exception ignored) {
                // ignore close failure
            }
        }
    }

    static byte[] gzip(byte[] data) throws IOException {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        try (GZIPOutputStream gzipOutputStream = new GZIPOutputStream(outputStream)) {
            gzipOutputStream.write(data);
        }
        return outputStream.toByteArray();
    }

    static byte[] gunzip(byte[] data) throws IOException {
        try (GZIPInputStream gzipInputStream = new GZIPInputStream(new ByteArrayInputStream(data));
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int length;
            while ((length = gzipInputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, length);
            }
            return outputStream.toByteArray();
        }
    }
}
