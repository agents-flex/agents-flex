package com.agentsflex.audio.volc;

import com.agentsflex.core.audio.stt.SpeechToTextOptions;
import com.agentsflex.core.audio.stt.SpeechToTextResponse;
import com.agentsflex.core.audio.stt.SpeechToTextResultType;
import com.agentsflex.core.audio.stt.StreamingSpeechToTextListener;
import com.agentsflex.core.audio.stt.StreamingSpeechToTextModel;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Assume;
import org.junit.Test;

public class VolcStreamingSttLiveIntegrationTest {

    @Test
    public void transcribesMeetingRecordingAndReportsSpeakerIds() throws Exception {
        Assume.assumeTrue(Boolean.getBoolean("agentsflex.live-stt"));
        String apiKey = System.getenv("VOLC_API_KEY");
        String audioPath = System.getenv("AGENTSFLEX_STT_AUDIO");
        Assume.assumeTrue(apiKey != null && !apiKey.isBlank());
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
        VolcStreamingSpeechToTextConfig config = new VolcStreamingSpeechToTextConfig();
        config.setApiKey(apiKey);

        try (VolcStreamingSpeechToTextModel model = new VolcStreamingSpeechToTextModel(config)) {
            model.addListener(new StreamingSpeechToTextListener() {
                @Override
                public void onStart() {
                    started.countDown();
                }

                @Override
                public void onPartialResult(SpeechToTextResponse response) {
                    validateResponse(response, SpeechToTextResultType.PARTIAL, contractViolations);
                }

                @Override
                public void onResult(SpeechToTextResponse response) {
                    validateResponse(response, SpeechToTextResultType.FINAL, contractViolations);
                    finalResults.incrementAndGet();
                    if (response.getResult() != null)
                        recognizedCharacters.addAndGet(response.getResult().length());
                    structuredSegments.addAndGet(response.getSegments().size());
                    addSpeakerId(response, speakerIds);
                }

                @Override
                public void onComplete() {
                    completed.set(true);
                }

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
                throw new AssertionError("Timed out waiting for Volcengine streaming session to start");
            rethrow(failure.get());
            sendAtRealtimeRate(model, pcm);
            model.finish(45_000L);
            rethrow(failure.get());
        }

        if (finalResults.get() == 0 || structuredSegments.get() == 0 || recognizedCharacters.get() == 0)
            throw new AssertionError("Volcengine streaming STT returned no final transcript");
        if (speakerIds.isEmpty())
            throw new AssertionError("Volcengine Realtime STT returned no speaker IDs");
        if (contractViolations.get() > 0 || !completed.get())
            throw new AssertionError("Volcengine streaming STT violated the typed response or completion contract");
        System.out.printf("VOLC_STREAM finalResults=%d structuredSegments=%d recognizedCharacters=%d speakerIds=%s%n",
            finalResults.get(), structuredSegments.get(), recognizedCharacters.get(), speakerIds);
    }

    static byte[] readPcmPayload(Path path) throws IOException {
        byte[] wav = Files.readAllBytes(path);
        if (wav.length < 44 || wav[0] != 'R' || wav[1] != 'I' || wav[2] != 'F' || wav[3] != 'F'
            || wav[8] != 'W' || wav[9] != 'A' || wav[10] != 'V' || wav[11] != 'E')
            throw new IllegalArgumentException("Audio must be a PCM WAV file");
        return java.util.Arrays.copyOfRange(wav, 44, wav.length);
    }

    static void sendAtRealtimeRate(
        StreamingSpeechToTextModel model,
        byte[] pcm)
        throws InterruptedException {
        int chunkBytes = 3200;
        for (int offset = 0; offset < pcm.length; offset += chunkBytes) {
            int length = Math.min(chunkBytes, pcm.length - offset);
            model.sendAudio(java.util.Arrays.copyOfRange(pcm, offset, offset + length));
            TimeUnit.MILLISECONDS.sleep(Math.max(1, length * 1000L / 32000L));
        }
    }

    static void addSpeakerId(
        SpeechToTextResponse response,
        Set<String> speakerIds) {
        response.getSegments().stream()
            .map(segment -> segment.getSpeakerId())
            .filter(speakerId -> speakerId != null && !speakerId.trim().isEmpty())
            .forEach(speakerIds::add);
    }

    static void rethrow(Throwable failure) {
        if (failure != null)
            throw new AssertionError("Volcengine streaming STT failed", failure);
    }

    static void validateResponse(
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
