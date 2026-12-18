package com.agentsflex.audio.aliyun;

import com.agentsflex.core.audio.stt.SpeechToTextOptions;
import com.agentsflex.core.audio.stt.SpeechToTextResponse;
import com.agentsflex.core.audio.stt.SpeechToTextResultType;
import com.agentsflex.core.audio.stt.StreamingSpeechToTextListener;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Assume;
import org.junit.Test;

/**
 * 阿里云流式识别真实服务集成测试，验证真实录音转写和结构化最终结果。
 */
public class AliyunStreamingSttLiveIntegrationTest {

    /**
    * 使用真实录音执行阿里云流式识别，并核对最终片段、识别文本和会话完成事件。
    */
    @Test
    public void transcribesRealRecordingIntoStructuredSegments() throws Exception {
        Assume.assumeTrue(Boolean.getBoolean("agentsflex.live-stt"));
        String appKey = System.getenv("ALIYUN_NLS_APP_KEY");
        String accessKeyId = System.getenv("ALIYUN_ACCESS_KEY_ID");
        String accessKeySecret = System.getenv("ALIYUN_ACCESS_KEY_SECRET");
        String audioPath = System.getenv("AGENTSFLEX_STT_AUDIO");
        Assume.assumeTrue(appKey != null && !appKey.trim().isEmpty());
        Assume.assumeTrue(accessKeyId != null && !accessKeyId.trim().isEmpty());
        Assume.assumeTrue(accessKeySecret != null && !accessKeySecret.trim().isEmpty());
        Assume.assumeTrue(audioPath != null && !audioPath.trim().isEmpty());

        byte[] pcm = readPcmPayload(Path.of(audioPath));
        AtomicInteger finalResults = new AtomicInteger();
        AtomicInteger structuredSegments = new AtomicInteger();
        AtomicInteger recognizedCharacters = new AtomicInteger();
        AtomicInteger contractViolations = new AtomicInteger();
        AtomicBoolean completed = new AtomicBoolean();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        CountDownLatch started = new CountDownLatch(1);
        AliyunSpeechToTextConfig config = new AliyunSpeechToTextConfig();
        config.setAppKey(appKey);
        config.setAccessKeyId(accessKeyId);
        config.setAccessKeySecret(accessKeySecret);

        try (AliyunStreamingSpeechToTextModel model = new AliyunStreamingSpeechToTextModel(config)) {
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
                    structuredSegments.addAndGet(response.getSegments().size());
                    if (response.getResult() != null) {
                        recognizedCharacters.addAndGet(response.getResult().length());
                    }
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
            model.init(options);
            if (!started.await(15, TimeUnit.SECONDS)) {
                throw new AssertionError("Timed out waiting for Aliyun streaming session to start");
            }
            rethrow(failure.get());
            sendAtRealtimeRate(model, pcm);
            model.finish(45_000L);
            rethrow(failure.get());
        }

        if (finalResults.get() == 0 || structuredSegments.get() == 0 || recognizedCharacters.get() == 0) {
            throw new AssertionError("Aliyun streaming STT returned no structured final transcript");
        }
        if (contractViolations.get() > 0 || !completed.get()) {
            throw new AssertionError("Aliyun streaming STT violated the typed response or completion contract");
        }
        System.out.printf("ALIYUN_STREAM finalResults=%d structuredSegments=%d recognizedCharacters=%d%n",
            finalResults.get(), structuredSegments.get(), recognizedCharacters.get());
    }

    /**
     * 读取 WAV 文件并移除 PCM 文件头，返回可直接发送的原始音频字节。
     */
    private byte[] readPcmPayload(Path path) throws IOException {
        byte[] wav = Files.readAllBytes(path);
        if (wav.length < 44 || wav[0] != 'R' || wav[1] != 'I' || wav[2] != 'F' || wav[3] != 'F'
            || wav[8] != 'W' || wav[9] != 'A' || wav[10] != 'V' || wav[11] != 'E') {
            throw new IllegalArgumentException("Audio must be a PCM WAV file");
        }
        return Arrays.copyOfRange(wav, 44, wav.length);
    }

    /**
     * 按录音时长分块发送 PCM，模拟实时输入节奏。
     */
    private void sendAtRealtimeRate(AliyunStreamingSpeechToTextModel model, byte[] pcm)
        throws InterruptedException {
        int chunkBytes = 3200;
        for (int offset = 0; offset < pcm.length; offset += chunkBytes) {
            int length = Math.min(chunkBytes, pcm.length - offset);
            model.sendAudio(Arrays.copyOfRange(pcm, offset, offset + length));
            TimeUnit.MILLISECONDS.sleep(Math.max(1, length * 1000L / 32000L));
        }
    }

    /**
     * 将异步回调记录的异常转换为测试失败，避免识别错误被静默忽略。
     */
    private void rethrow(Throwable failure) {
        if (failure != null) {
            throw new AssertionError("Aliyun streaming STT failed", failure);
        }
    }

    /**
     * 检查响应类型、片段文本和时间范围，并统计违反响应约定的情况。
     */
    private void validateResponse(
        SpeechToTextResponse response,
        SpeechToTextResultType expectedType,
        AtomicInteger contractViolations) {
        if (response.getResultType() != expectedType) {
            contractViolations.incrementAndGet();
        }
        for (com.agentsflex.core.audio.stt.SpeechToTextSegment segment : response.getSegments()) {
            if (segment.getText() == null || segment.getText().trim().isEmpty()) {
                contractViolations.incrementAndGet();
            }
            if (segment.getStartTimeMs() != null && segment.getEndTimeMs() != null
                && segment.getEndTimeMs() < segment.getStartTimeMs()) {
                contractViolations.incrementAndGet();
            }
        }
    }
}
