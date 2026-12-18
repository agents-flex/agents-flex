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

/**
 * 语音识别选项和流式事件状态测试，检查默认值及终态派发行为。
 */
public class SpeechToTextOptionsTest {

    /**
    * 验证未设置的识别选项会正确采用调用方提供的默认值。
    */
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

    /**
    * 验证显式设置的音频和识别选项可以正确读取。
    */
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

    /**
    * 验证流式事件顺序正确，且单个监听器异常不会影响其他监听器。
    */
    @Test
    public void testAbstractModelListenerDispatch() {
        TestStreamingModel model = new TestStreamingModel();
        final List<String> events = new ArrayList<>();
        model.addListener(new StreamingSpeechToTextListener() {
            /**
             * 识别连接就绪后释放启动等待，使测试可以开始后续音频发送。
             */
            @Override
            public void onStart() {
                throw new RuntimeException("listener error should be isolated");
            }
        });
        model.addListener(new StreamingSpeechToTextListener() {
            /**
             * 识别连接就绪后释放启动等待，使测试可以开始后续音频发送。
             */
            @Override
            public void onStart() {
                events.add("start");
            }

            /**
             * 接收中间识别响应，并校验其类型和片段字段符合约定。
             */
            @Override
            public void onPartialResult(SpeechToTextResponse response) {
                events.add("partial:" + response.getResult() + ":" + response.getResultType());
            }

            /**
             * 接收已确认的识别响应，校验结构并累计最终结果统计。
             */
            @Override
            public void onResult(SpeechToTextResponse response) {
                events.add("result:" + response.getResult() + ":" + response.getResultType());
            }

            /**
             * 保存首次异步识别错误，并唤醒等待启动的测试线程。
             */
            @Override
            public void onError(Throwable throwable) {
                events.add("error:" + throwable.getMessage());
            }

            /**
             * 记录服务端已完成本次流式识别。
             */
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

    /**
    * 验证错误会使会话进入终态，重复错误和后续事件不会再次派发。
    */
    @Test
    public void errorIsTerminalAndDeliveredOnce() {
        TestStreamingModel model = new TestStreamingModel();
        List<String> events = new ArrayList<>();
        model.addListener(new StreamingSpeechToTextListener() {
            /**
             * 保存首次异步识别错误，并唤醒等待启动的测试线程。
             */
            @Override
            public void onError(Throwable throwable) {
                events.add("error:" + throwable.getMessage());
            }

            /**
             * 记录服务端已完成本次流式识别。
             */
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
    /**
     * 供单元测试主动触发识别生命周期事件的轻量模型实现。
     */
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
        /**
         * 实现测试模型初始化入口；该模型无需连接外部识别服务。
         */
        @Override
        public void init(SpeechToTextOptions options) {
        }

        @Override
        /**
         * 实现测试模型音频发送入口；测试通过显式触发事件验证派发行为。
         */
        @Override
        public void sendAudio(byte[] audioData) {
        }

        @Override
        /**
         * 实现测试模型结束入口；生命周期由测试代码直接控制。
         */
        @Override
        public void finish(long timeoutMillis) {
        }

        @Override
        /**
         * 实现测试模型资源关闭入口；该模型不持有外部资源。
         */
        @Override
        public void close() {
        }
    }
}
