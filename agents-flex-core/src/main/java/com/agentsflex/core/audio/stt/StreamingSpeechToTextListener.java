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

/**
 * 流式语音识别事件监听器，接收会话状态、识别结果和错误通知。
 */
public interface StreamingSpeechToTextListener {

    /**
     * 连接 / 会话已就绪，可以开始发送音频。
     */
    default void onStart() {
    }

    /**
     * 中间识别结果。响应的 {@link SpeechToTextResponse#getResultType()} 为 {@link SpeechToTextResultType#PARTIAL}。
     */
    default void onPartialResult(SpeechToTextResponse response) {
    }

    /**
     * 已确认的识别结果片段。响应的 {@link SpeechToTextResponse#getResultType()} 为 {@link SpeechToTextResultType#FINAL}。
     */
    default void onResult(SpeechToTextResponse response) {
    }

    /**
     * 识别过程发生错误。
     *
     * @param throwable 异常
     */
    default void onError(Throwable throwable) {
    }

    /**
     * 本次流式识别会话结束（音频发送完成且服务端最终结果已返回）。
     */
    default void onComplete() {
    }
}
