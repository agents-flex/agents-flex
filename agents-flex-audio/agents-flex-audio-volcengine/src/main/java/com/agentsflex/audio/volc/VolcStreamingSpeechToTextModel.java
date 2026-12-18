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

import com.agentsflex.core.audio.stt.AbstractStreamingSpeechToTextModel;
import com.agentsflex.core.audio.stt.SpeechToTextOptions;
import com.agentsflex.core.audio.stt.SpeechToTextResponse;
import com.agentsflex.core.audio.stt.SpeechToTextSegment;
import com.agentsflex.core.model.client.OkHttpClientUtil;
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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 火山引擎实时语音识别适配器，负责协议交互、结果去重和会话生命周期管理。
 */
public class VolcStreamingSpeechToTextModel extends AbstractStreamingSpeechToTextModel {

    /**
     * 本类日志记录器，用于输出实时识别过程的诊断信息。
     */
    private static final Logger log = LoggerFactory.getLogger(VolcStreamingSpeechToTextModel.class);
    /**
     * 发送队列操作的最长等待时长，单位为毫秒。
     */
    private static final long SEND_QUEUE_TIMEOUT_MILLIS = 30_000L;

    /**
     * 火山引擎实时识别连接及认证配置。
     */
    private final VolcStreamingSpeechToTextConfig config;
    /**
     * 用于建立 WebSocket 连接的 HTTP 客户端。
     */
    private final OkHttpClient okHttpClient;
    /**
     * 会话结束标记，用于防止重复执行结束操作。
     */
    private final AtomicBoolean finished = new AtomicBoolean(false);
    /**
     * 已派发最终片段的去重键集合。
     */
    private final Set<String> emittedFinalKeys = ConcurrentHashMap.newKeySet();
    /**
     * 各识别片段最新中间文本的缓存，用于过滤重复更新。
     */
    private final ConcurrentHashMap<String, String> partialTexts = new ConcurrentHashMap<>();

    /**
     * 当前实时识别连接。
     */
    private volatile WebSocket webSocket;
    /**
     * 等待 WebSocket 握手完成的同步信号。
     */
    private volatile CountDownLatch openLatch;
    /**
     * 等待服务端确认会话创建的同步信号。
     */
    private volatile CountDownLatch createdLatch;
    /**
     * 等待服务端完成识别的同步信号。
     */
    private volatile CountDownLatch completeLatch;
    /**
     * WebSocket 建连阶段记录的异常。
     */
    private volatile Throwable openError;
    /**
     * 实时会话阶段记录的异常。
     */
    private volatile Throwable sessionError;
    /**
     * 当前 WebSocket 是否已成功连接。
     */
    private volatile boolean connected;
    /**
     * 服务端返回的请求日志标识，供故障定位使用。
     */
    private volatile String logId;

    public VolcStreamingSpeechToTextModel(VolcStreamingSpeechToTextConfig config) {
        this(config, null);
    }

    public VolcStreamingSpeechToTextModel(VolcStreamingSpeechToTextConfig config, OkHttpClient okHttpClient) {
        this.config = config;
        this.okHttpClient = okHttpClient != null ? okHttpClient : OkHttpClientUtil.buildDefaultClient();
    }

    /**
     * 返回当前火山引擎实时识别配置。
     */
    public VolcStreamingSpeechToTextConfig getConfig() {
        return config;
    }

    /**
     * 返回当前会话的服务端日志标识，用于定位请求记录。
     */
    public String getLogId() {
        return logId;
    }

    /**
     * 建立火山引擎实时识别连接并发送会话创建参数。
     */
    @Override
    public synchronized void init(SpeechToTextOptions options) {
        if (webSocket != null) {
            return;
        }
        if (config == null || config.getApiKey() == null || config.getApiKey().trim().isEmpty()) {
            throw new IllegalArgumentException("Volcengine Realtime STT requires apiKey.");
        }

        this.options = options != null ? options : new SpeechToTextOptions();
        validateOptions(this.options);
        finished.set(false);
        emittedFinalKeys.clear();
        partialTexts.clear();
        sessionError = null;
        openError = null;
        connected = false;
        openLatch = new CountDownLatch(1);
        createdLatch = new CountDownLatch(1);
        completeLatch = new CountDownLatch(1);

        Request request = new Request.Builder()
            .url(config.getWebSocketUrl())
            .addHeader("X-Api-Key", config.getApiKey())
            .build();
        webSocket = okHttpClient.newWebSocket(request, new WebSocketListener() {
            /**
             * WebSocket 握手成功后记录连接状态并唤醒初始化等待。
             */
            @Override
            public void onOpen(WebSocket socket, Response response) {
                logId = response.header("X-Tt-Logid");
                connected = true;
                log.debug("Volcengine Realtime ASR WebSocket connected, logId={}", logId);
                openLatch.countDown();
            }

            /**
             * 解析服务端文本事件并转发到实时识别事件处理流程。
             */

            @Override
            public void onMessage(WebSocket socket, String text) {
                handleTextMessage(text);
            }

            /**
             * 解析服务端文本事件并转发到实时识别事件处理流程。
             */

            @Override
            public void onMessage(WebSocket socket, ByteString bytes) {
                failSession(new IOException("Unexpected binary message from Volcengine Realtime ASR"));
            }

            /**
             * 收到服务端关闭通知时记录关闭状态并处理相应等待。
             */

            @Override
            public void onClosing(WebSocket socket, int code, String reason) {
                if (!isCompleted() && completeLatch.getCount() > 0) {
                    failSession(new IOException("Realtime WebSocket closed before session.closed: "
                        + code + " " + reason));
                }
                socket.close(code, reason);
            }

            /**
             * WebSocket 关闭后更新连接状态并检查会话是否完成。
             */

            @Override
            public void onClosed(WebSocket socket, int code, String reason) {
                connected = false;
                if (!isCompleted() && completeLatch.getCount() > 0) {
                    failSession(new IOException("Realtime WebSocket ended before session.closed: "
                        + code + " " + reason));
                }
            }

            /**
             * 记录 WebSocket 连接或传输错误，并将会话切换为失败状态。
             */

            @Override
            public void onFailure(WebSocket socket, Throwable throwable, Response response) {
                connected = false;
                openError = throwable;
                openLatch.countDown();
                failSession(throwable);
            }
        });

        try {
            await(openLatch, config.getConnectTimeoutMillis(), "connecting to Volcengine Realtime ASR");
            if (!connected) {
                throw new RuntimeException("Failed to connect to Volcengine Realtime ASR", openError);
            }
            sendEvent(buildSessionCreate(this.options));
            await(createdLatch, config.getConnectTimeoutMillis(), "creating Volcengine Realtime ASR session");
            rethrowSessionError();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            fireOnError(e);
            closeSocketQuietly();
            throw new RuntimeException("Interrupted while connecting to Volcengine Realtime ASR", e);
        } catch (Exception e) {
            fireOnError(e);
            closeSocketQuietly();
            throw e instanceof RuntimeException ? (RuntimeException) e
                : new RuntimeException("Failed to start Volcengine Realtime speech recognition", e);
        }
    }

    /**
     * 检查火山引擎流式识别选项是否满足协议支持的格式和采样率要求。
     */
    static void validateOptions(SpeechToTextOptions options) {
        String format = options.getFormatOrDefault("pcm");
        if (!"pcm".equalsIgnoreCase(format)) {
            throw new IllegalArgumentException("Volcengine Realtime streaming input must be PCM16LE.");
        }
        int sampleRate = options.getSampleRateOrDefault(16000);
        if (sampleRate != 8000 && sampleRate != 16000 && sampleRate != 22050 && sampleRate != 24000
            && sampleRate != 32000 && sampleRate != 44100 && sampleRate != 48000) {
            throw new IllegalArgumentException("Unsupported Volcengine Realtime PCM sample rate: " + sampleRate);
        }
    }

    /**
     * 根据识别选项构造火山引擎实时会话创建事件及服务端参数。
     */
    static JSONObject buildSessionCreate(SpeechToTextOptions options) {
        SpeechToTextOptions speechOptions = options != null ? options : new SpeechToTextOptions();
        JSONObject format = new JSONObject();
        format.put("type", "pcm");
        format.put("rate", speechOptions.getSampleRateOrDefault(16000));

        JSONObject transcription = new JSONObject();
        transcription.put("model", speechOptions.getMetadata("modelName", String.class, "seed-asr-realtime-2.0"));
        transcription.put("delay", speechOptions.getMetadata("delay", String.class, "high"));

        JSONObject turnDetection = new JSONObject();
        turnDetection.put("type", "server_vad");
        turnDetection.put("silence_duration_ms", speechOptions.getVadSilenceTimeOrDefault(800));

        JSONObject input = new JSONObject();
        input.put("format", format);
        input.put("transcription", transcription);
        input.put("turn_detection", turnDetection);

        JSONObject audio = new JSONObject();
        audio.put("input", input);

        JSONObject session = new JSONObject();
        session.put("id", UUID.randomUUID().toString());
        session.put("type", "transcription");
        session.put("audio", audio);

        JSONObject request = new JSONObject();
        if (speechOptions.getEnableSpeakerDiarizationOrDefault(false)) {
            request.put("enable_speaker_info", true);
        }

        JSONObject extension = new JSONObject();
        extension.put("request", request);

        JSONObject create = new JSONObject();
        create.put("type", "session.create");
        create.put("session", session);
        create.put("extension", extension);
        return create;
    }

    /**
     * 在指定时限内等待连接或会话信号，超时后抛出带操作信息的异常。
     */
    private void await(CountDownLatch latch, long timeoutMillis, String operation) throws InterruptedException {
        if (!latch.await(timeoutMillis, TimeUnit.MILLISECONDS)) {
            throw new RuntimeException("Timeout " + operation + " after " + timeoutMillis + "ms");
        }
    }

    /**
     * 检查异步回调记录的会话错误，并在同步操作中重新抛出。
     */
    private void rethrowSessionError() {
        Throwable error = sessionError;
        if (error != null) {
            throw new RuntimeException("Volcengine Realtime speech recognition failed", error);
        }
    }

    /**
     * 将一段 PCM 音频编码为协议消息并发送到实时识别会话。
     */
    @Override
    public void sendAudio(byte[] audioData) {
        if (audioData == null || audioData.length == 0) {
            return;
        }
        ensureInitialized();
        if (finished.get()) {
            throw new IllegalStateException("Volcengine Realtime ASR session is already finished");
        }
        JSONObject event = new JSONObject();
        event.put("type", "input_audio_buffer.append");
        event.put("audio", Base64.getEncoder().encodeToString(audioData));
        try {
            sendEvent(event);
        } catch (RuntimeException e) {
            fireOnError(e);
            throw e;
        }
    }

    /**
     * 在发送音频前惰性初始化会话，避免重复创建连接。
     */
    private synchronized void ensureInitialized() {
        if (webSocket == null) {
            init(new SpeechToTextOptions());
        }
    }

    /**
     * 向火山引擎 WebSocket 会话发送协议事件。
     */
    private synchronized void sendEvent(JSONObject event) {
        WebSocket socket = webSocket;
        if (socket == null || !connected) {
            throw new IllegalStateException("Volcengine Realtime ASR WebSocket is not connected");
        }
        event.put("event_id", "evt_" + UUID.randomUUID().toString().replace("-", ""));
        if (!socket.send(JSON.toJSONString(event))) {
            throw new IllegalStateException("WebSocket rejected Volcengine Realtime event");
        }
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(SEND_QUEUE_TIMEOUT_MILLIS);
        while (socket.queueSize() > 0) {
            if (System.nanoTime() >= deadline) {
                throw new RuntimeException("Timeout sending Volcengine Realtime event");
            }
            try {
                TimeUnit.MILLISECONDS.sleep(1L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Interrupted while sending Volcengine Realtime event", e);
            }
            if (sessionError != null) {
                throw new RuntimeException("Volcengine Realtime speech recognition failed", sessionError);
            }
        }
    }

    /**
     * 解析服务端文本消息，并按事件类型派发中间结果、最终结果或错误。
     */
    private void handleTextMessage(String text) {
        try {
            JSONObject event = JSON.parseObject(text);
            if (event == null) {
                throw new IOException("Empty JSON event from Volcengine Realtime ASR");
            }
            String type = event.getString("type");
            if (type == null) {
                return;
            }
            switch (type) {
                case "session.created":
                    createdLatch.countDown();
                    fireOnStart();
                    break;
                case "session.failed":
                    failSession(new RuntimeException("Volcengine Realtime session failed: " + event));
                    break;
                case "session.closed":
                    if (!finished.get()) {
                        failSession(new RuntimeException("Volcengine Realtime session closed before finish"));
                    } else {
                        fireOnComplete();
                        completeLatch.countDown();
                    }
                    break;
                case "conversation.item.input_audio_transcription.partial":
                    dispatchPartial(event);
                    break;
                case "conversation.item.input_audio_transcription.completed":
                    dispatchCompleted(event);
                    break;
                case "error":
                    log.warn("Recoverable Volcengine Realtime event error: {}", event);
                    break;
                default:
                    break;
            }
        } catch (Exception e) {
            failSession(e);
        }
    }

    /**
     * 过滤重复的临时文本，并将变化内容转换为统一中间响应。
     */
    private void dispatchPartial(JSONObject event) {
        // 相同片段的中间文本可能重复到达，仅在文本发生变化时通知监听器。
        if (!options.getEnableIntermediateResultOrDefault(true)) {
            return;
        }
        String text = event.getString("partial_transcript");
        if (text == null || text.trim().isEmpty()) {
            return;
        }
        String itemId = event.getString("item_id");
        String key = itemId != null ? itemId : event.getString("event_id");
        if (key == null) {
            key = UUID.randomUUID().toString();
        }
        String previous = partialTexts.put(key, text);
        if (text.equals(previous)) {
            return;
        }
        SpeechToTextResponse response = SpeechToTextResponse.of(text);
        response.setTranscript(text);
        response.addSegment(new SpeechToTextSegment(text));
        response.putMetadata("final", false);
        response.putMetadataIfPresent("fullText", text);
        response.putMetadataIfPresent("itemId", itemId);
        response.putMetadataIfPresent("eventId", event.getString("event_id"));
        fireOnPartialResult(response);
    }

    /**
     * 处理服务端完成事件、清理中间文本缓存并派发最终片段。
     */
    private void dispatchCompleted(JSONObject event) {
        // 最终事件到达后清理该片段的中间文本缓存，避免残留状态占用会话。
        String transcript = event.getString("transcript");
        String itemId = event.getString("item_id");
        if (itemId != null) {
            partialTexts.remove(itemId);
        }
        JSONObject extension = event.getJSONObject("extension");
        JSONArray segments = extension != null ? extension.getJSONArray("segments") : null;
        if (segments == null || segments.isEmpty()) {
            emitFinal(transcript, transcript, itemId, null);
            return;
        }
        for (int index = 0; index < segments.size(); index++) {
            JSONObject segment = segments.getJSONObject(index);
            if (segment != null) {
                emitFinal(segment.getString("text"), transcript, itemId, segment);
            }
        }
    }

    /**
     * 将服务端最终片段映射为统一响应，并抑制重复结果。
     */
    private void emitFinal(String text, String fullText, String itemId, JSONObject segment) {
        // 最终片段按稳定键去重，避免服务端重发事件导致重复回调。
        if (text == null || text.trim().isEmpty()) {
            return;
        }
        String start = segment != null ? segment.getString("start_ms") : null;
        String end = segment != null ? segment.getString("end_ms") : null;
        String key = itemId + "|" + start + "|" + end + "|" + text;
        if (!emittedFinalKeys.add(key)) {
            return;
        }
        fireOnResult(buildResponse(text, fullText, itemId, segment));
    }

    /**
     * 构造火山引擎识别响应，映射文本快照、片段时间和说话人信息。
     */
    static SpeechToTextResponse buildResponse(String text, String fullText, String itemId, JSONObject segment) {
        SpeechToTextResponse response = SpeechToTextResponse.of(text);
        response.setTranscript(fullText);
        response.putMetadata("final", true);
        response.putMetadataIfPresent("fullText", fullText);
        response.putMetadataIfPresent("itemId", itemId);
        SpeechToTextSegment resultSegment = new SpeechToTextSegment(text);
        resultSegment.setId(itemId);
        if (segment != null) {
            Long startTimeMs = asLong(segment.get("start_ms"));
            Long endTimeMs = asLong(segment.get("end_ms"));
            response.putMetadataIfPresent("beginTime", startTimeMs);
            response.putMetadataIfPresent("endTime", endTimeMs);
            resultSegment.setStartTimeMs(startTimeMs);
            resultSegment.setEndTimeMs(endTimeMs);
            String speakerId = segment.getString("speaker");
            if (speakerId == null) {
                speakerId = segment.getString("speaker_id");
            }
            if (speakerId != null && !speakerId.trim().isEmpty()) {
                response.putMetadata("speakerId", speakerId);
            }
            resultSegment.setSpeakerId(speakerId);
            resultSegment.setConfidence(asDouble(segment.get("confidence")));
        }
        response.addSegment(resultSegment);
        return response;
    }

    /**
     * 将服务端数值转换为 Long；值不可转换时返回空值。
     */
    private static Long asLong(Object value) {
        return value instanceof Number ? ((Number) value).longValue() : null;
    }

    /**
     * 将服务端数值转换为 Double；值不可转换时返回空值。
     */
    private static Double asDouble(Object value) {
        return value instanceof Number ? ((Number) value).doubleValue() : null;
    }

    /**
     * 记录会话失败原因、唤醒等待操作并通知监听器。
     */
    private void failSession(Throwable error) {
        if (sessionError == null) {
            sessionError = error;
            fireOnError(error);
        }
        CountDownLatch opening = openLatch;
        if (opening != null) {
            opening.countDown();
        }
        CountDownLatch creating = createdLatch;
        if (creating != null) {
            creating.countDown();
        }
        CountDownLatch complete = completeLatch;
        if (complete != null) {
            complete.countDown();
        }
        if (isStarted()) {
            fireOnComplete();
        }
    }

    /**
     * 发送结束信号并等待服务端返回最终识别结果或超时。
     */
    @Override
    public void finish(long timeoutMillis) {
        if (!finished.compareAndSet(false, true)) {
            return;
        }
        if (webSocket == null) {
            return;
        }
        try {
            JSONObject closeEvent = new JSONObject();
            closeEvent.put("type", "session.close");
            sendEvent(closeEvent);
            await(completeLatch, Math.max(0L, timeoutMillis), "waiting for Volcengine Realtime session.closed");
            rethrowSessionError();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            fireOnError(e);
            throw new RuntimeException("Interrupted while finishing Volcengine Realtime speech recognition", e);
        } catch (RuntimeException e) {
            fireOnError(e);
            throw e;
        }
    }

    /**
     * 关闭实时识别连接并释放会话资源。
     */
    @Override
    public void close() throws IOException {
        finished.set(true);
        closeSocketQuietly();
        CountDownLatch opening = openLatch;
        if (opening != null) {
            opening.countDown();
        }
        CountDownLatch creating = createdLatch;
        if (creating != null) {
            creating.countDown();
        }
        CountDownLatch complete = completeLatch;
        if (complete != null) {
            complete.countDown();
        }
    }

    /**
     * 尽力关闭 WebSocket 并释放资源，忽略清理阶段的异常。
     */
    private void closeSocketQuietly() {
        WebSocket socket = webSocket;
        webSocket = null;
        connected = false;
        if (socket != null) {
            try {
                socket.close(1000, "normal closure");
            } catch (Exception e) {
                log.debug("Failed to close Volcengine Realtime ASR WebSocket", e);
            }
        }
    }
}
