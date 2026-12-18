package com.agentsflex.audio.tencent;

import com.agentsflex.core.audio.stt.SpeechToTextOptions;
import com.agentsflex.core.audio.stt.SpeechToTextResponse;
import com.agentsflex.core.audio.stt.SpeechToTextResultType;
import com.agentsflex.core.audio.stt.StreamingSpeechToTextListener;
import com.agentsflex.core.audio.stt.StreamingSpeechToTextModel;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Assume;
import org.junit.Test;

/**
 * 腾讯云流式识别真实服务集成测试，验证真实会议录音转写及说话人标识。
 */
public class TencentStreamingSttLiveIntegrationTest {

    /**
    * 使用会议录音执行腾讯云流式识别，并核对最终片段及说话人标识。
    */
    @Test
    public void transcribesMeetingRecordingAndReportsSpeakerIds() throws Exception {
        Assume.assumeTrue(Boolean.getBoolean("agentsflex.live-stt"));
        String appId = System.getenv("TENCENT_APP_ID");
        String secretId = System.getenv("TENCENT_SECRET_ID");
        String secretKey = System.getenv("TENCENT_SECRET_KEY");
        String audioPath = System.getenv("AGENTSFLEX_STT_AUDIO");
        Assume.assumeTrue(appId != null && !appId.isBlank());
        Assume.assumeTrue(secretId != null && !secretId.isBlank());
        Assume.assumeTrue(secretKey != null && !secretKey.isBlank());
        Assume.assumeTrue(audioPath != null && !audioPath.isBlank());

        byte[] pcm = readPcmPayload(Path.of(audioPath));
        Set<String> speakerIds = new TreeSet<>();
        AtomicInteger finalResults = new AtomicInteger();
        AtomicInteger structuredSegments = new AtomicInteger();
        AtomicInteger recognizedCharacters = new AtomicInteger();
        AtomicInteger contractViolations = new AtomicInteger();
        AtomicBoolean completed = new AtomicBoolean();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        CountDownLatch started = new CountDownLatch(1);
        TencentSpeechToTextConfig config = new TencentSpeechToTextConfig();
        config.setAppId(appId);
        config.setSecretId(secretId);
        config.setSecretKey(secretKey);
        config.setEngineModel("16k_zh_en_speaker");

        try (TencentStreamingSpeechToTextModel model = new TencentStreamingSpeechToTextModel(config)) {
            model.addListener(new StreamingSpeechToTextListener() {
                /**
                 * 识别连接就绪后释放启动等待，使测试可以开始后续音频发送。
                 */
                @Override
                public void onStart() {
                    started.countDown();
                }

                /**
                 * 接收中间识别响应，并校验其类型和片段字段符合约定。
                 */
                @Override
                public void onPartialResult(SpeechToTextResponse response) {
                    validateResponse(response, SpeechToTextResultType.PARTIAL, contractViolations);
                }

                /**
                 * 接收已确认的识别响应，校验结构并累计最终结果统计。
                 */
                @Override
                public void onResult(SpeechToTextResponse response) {
                    validateResponse(response, SpeechToTextResultType.FINAL, contractViolations);
                    finalResults.incrementAndGet();
                    if (response.getResult() != null)
                        recognizedCharacters.addAndGet(response.getResult().length());
                    structuredSegments.addAndGet(response.getSegments().size());
                    addSpeakerId(response, speakerIds);
                }

                /**
                 * 记录服务端已完成本次流式识别。
                 */
                @Override
                public void onComplete() {
                    completed.set(true);
                }

                /**
                 * 保存首次异步识别错误，并唤醒等待启动的测试线程。
                 */
                @Override
                public void onError(Throwable throwable) {
                    failure.compareAndSet(null, throwable);
                    started.countDown();
                }
            });

            SpeechToTextOptions options = new SpeechToTextOptions();
            options.setFormat("pcm");
            options.setSampleRate(16000);
            options.setEnableSpeakerDiarization(true);
            model.init(options);
            if (!started.await(15, TimeUnit.SECONDS))
                throw new AssertionError("Timed out waiting for Tencent streaming session to start");
            rethrow(failure.get());
            sendAtRealtimeRate(model, pcm);
            model.finish(45_000L);
            rethrow(failure.get());
        }

        if (finalResults.get() == 0 || structuredSegments.get() == 0 || recognizedCharacters.get() == 0)
            throw new AssertionError("Tencent streaming STT returned no final transcript");
        if (speakerIds.isEmpty())
            throw new AssertionError("Tencent streaming STT returned no speaker IDs");
        if (contractViolations.get() > 0 || !completed.get())
            throw new AssertionError("Tencent streaming STT violated the typed response or completion contract");
        System.out.printf("TENCENT_STREAM finalResults=%d structuredSegments=%d recognizedCharacters=%d speakerIds=%s%n",
            finalResults.get(), structuredSegments.get(), recognizedCharacters.get(), speakerIds);
    }

    /**
     * 读取 WAV 文件并移除 PCM 文件头，返回可直接发送的原始音频字节。
     */
    private byte[] readPcmPayload(Path path) throws IOException {
        byte[] wav = Files.readAllBytes(path);
        if (wav.length < 44 || wav[0] != 'R' || wav[1] != 'I' || wav[2] != 'F' || wav[3] != 'F'
            || wav[8] != 'W' || wav[9] != 'A' || wav[10] != 'V' || wav[11] != 'E')
            throw new IllegalArgumentException("Audio must be a PCM WAV file");
        return Arrays.copyOfRange(wav, 44, wav.length);
    }

    /**
     * 按录音时长分块发送 PCM，模拟实时输入节奏。
     */
    private void sendAtRealtimeRate(StreamingSpeechToTextModel model, byte[] pcm) throws InterruptedException {
        int chunkBytes = 3200;
        for (int offset = 0; offset < pcm.length; offset += chunkBytes) {
            int length = Math.min(chunkBytes, pcm.length - offset);
            model.sendAudio(Arrays.copyOfRange(pcm, offset, offset + length));
            TimeUnit.MILLISECONDS.sleep(Math.max(1, length * 1000L / 32000L));
        }
    }

    /**
     * 从响应片段中收集非空说话人标识，供集成测试进行断言。
     */
    private void addSpeakerId(SpeechToTextResponse response, Set<String> speakerIds) {
        response.getSegments().stream()
            .map(segment -> segment.getSpeakerId())
            .filter(speakerId -> speakerId != null && !speakerId.trim().isEmpty())
            .forEach(speakerIds::add);
    }

    /**
     * 将异步回调记录的异常转换为测试失败，避免识别错误被静默忽略。
     */
    private void rethrow(Throwable failure) {
        if (failure != null)
            throw new AssertionError("Tencent streaming STT failed", failure);
    }

    /**
     * 检查响应类型、片段文本和时间范围，并统计违反响应约定的情况。
     */
    private void validateResponse(
        SpeechToTextResponse response,
        SpeechToTextResultType expectedType,
        AtomicInteger contractViolations) {
        if (response.getResultType() != expectedType)
            contractViolations.incrementAndGet();
        for (com.agentsflex.core.audio.stt.SpeechToTextSegment segment : response.getSegments()) {
            if (segment.getText() == null || segment.getText().trim().isEmpty())
                contractViolations.incrementAndGet();
            if (segment.getStartTimeMs() != null && segment.getEndTimeMs() != null
                && segment.getEndTimeMs() < segment.getStartTimeMs())
                contractViolations.incrementAndGet();
        }
    }
}
