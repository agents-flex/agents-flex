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

import java.io.Closeable;
import java.io.IOException;

public interface StreamingSpeechToTextModel extends Closeable {

    /**
     * 添加监听器。
     */
    void addListener(StreamingSpeechToTextListener listener);

    /**
     * 初始化并建立识别会话。
     */
    void init(SpeechToTextOptions options);

    /**
     * 发送一块音频数据。
     */
    void sendAudio(byte[] audioData);

    /**
     * 结束音频输入，等待服务端返回最终结果。
     */
    default void finish() {
        finish(10_000L);
    }

    /**
     * 结束音频输入，等待服务端返回最终结果。
     */
    void finish(long timeoutMillis);

    @Override
    void close() throws IOException;
}
