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
package com.agentsflex.core.audio.stt;

import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class SpeechToTextOptionsTest {

    @Test
    public void testDefaults() {
        SpeechToTextOptions options = new SpeechToTextOptions();
        Assert.assertEquals("mp3", options.getFormatOrDefault("mp3"));
        Assert.assertEquals(16000, options.getSampleRateOrDefault(16000));
        Assert.assertTrue(options.getEnableIntermediateResultOrDefault(true));
        Assert.assertTrue(options.getEnablePunctuationOrDefault(true));
        Assert.assertTrue(options.getEnableItnOrDefault(true));
        Assert.assertEquals(2000, options.getVadSilenceTimeOrDefault(2000));
    }

    @Test
    public void testCustomValues() {
        SpeechToTextOptions options = new SpeechToTextOptions();
        options.setFormat("pcm");
        options.setSampleRate(8000);
        options.setEnableIntermediateResult(false);
        options.setEnablePunctuation(false);
        options.setEnableItn(false);
        options.setVadSilenceTime(1500);

        Assert.assertEquals("pcm", options.getFormatOrDefault("mp3"));
        Assert.assertEquals(8000, options.getSampleRateOrDefault(16000));
        Assert.assertFalse(options.getEnableIntermediateResultOrDefault(true));
        Assert.assertFalse(options.getEnablePunctuationOrDefault(true));
        Assert.assertFalse(options.getEnableItnOrDefault(true));
        Assert.assertEquals(1500, options.getVadSilenceTimeOrDefault(2000));
    }

    @Test
    public void testAbstractModelListenerDispatch() {
        TestStreamingModel model = new TestStreamingModel();
        final List<String> events = new ArrayList<>();
        model.addListener(new StreamingSpeechToTextListener() {
            @Override
            public void onStart() {
                throw new RuntimeException("listener error should be isolated");
            }
        });
        model.addListener(new StreamingSpeechToTextListener() {
            @Override
            public void onStart() {
                events.add("start");
            }

            @Override
            public void onPartialResult(SpeechToTextResponse response) {
                events.add("partial:" + response.getResult() + ":" + response.getResultType());
            }

            @Override
            public void onResult(SpeechToTextResponse response) {
                events.add("result:" + response.getResult() + ":" + response.getResultType());
            }

            @Override
            public void onError(Throwable throwable) {
                events.add("error:" + throwable.getMessage());
            }

            @Override
            public void onComplete() {
                events.add("complete");
            }
        });

        model.emitStart();
        model.emitStart();
        model.emitPartial("你好");
        model.emitResult("你好。");
        model.emitComplete();
        model.emitPartial("late partial");
        model.emitResult("late final");
        model.emitError("late error");
        model.emitComplete();

        Assert.assertEquals(Arrays.asList(
            "start",
            "partial:你好:PARTIAL",
            "result:你好。:FINAL",
            "complete"
        ), events);
    }

    @Test
    public void errorIsTerminalAndDeliveredOnce() {
        TestStreamingModel model = new TestStreamingModel();
        List<String> events = new ArrayList<>();
        model.addListener(new StreamingSpeechToTextListener() {
            @Override
            public void onError(Throwable throwable) {
                events.add("error:" + throwable.getMessage());
            }

            @Override
            public void onComplete() {
                events.add("complete");
            }
        });

        model.emitStart();
        model.emitError("failure");
        model.emitError("duplicate failure");
        model.emitResult("late final");
        model.emitComplete();

        Assert.assertEquals(Arrays.asList("error:failure"), events);
    }

    private static class TestStreamingModel extends AbstractStreamingSpeechToTextModel {
        void emitStart() {
            fireOnStart();
        }

        void emitPartial(String text) {
            fireOnPartialResult(SpeechToTextResponse.of(text));
        }

        void emitResult(String text) {
            fireOnResult(SpeechToTextResponse.of(text));
        }

        void emitComplete() {
            fireOnComplete();
        }

        void emitError(String message) {
            fireOnError(new RuntimeException(message));
        }

        @Override
        public void init(SpeechToTextOptions options) {
        }

        @Override
        public void sendAudio(byte[] audioData) {
        }

        @Override
        public void finish(long timeoutMillis) {
        }

        @Override
        public void close() {
        }
    }
}
