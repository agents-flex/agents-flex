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

import com.agentsflex.core.util.StringUtil;

/**
 * 火山引擎 Realtime 流式语音识别配置。
 */
public class VolcStreamingSpeechToTextConfig extends BaseVolcConfig {
    public static final String DEFAULT_WEB_SOCKET_URL = "wss://openspeech.bytedance.com/api/v3/speech-to-text/realtime";

    /**
     * 实时识别 WebSocket 地址，未配置时使用火山引擎默认值。
     */
    private String webSocketUrl = DEFAULT_WEB_SOCKET_URL;
    /**
     * 建立实时识别连接的最长等待时间，单位为毫秒。
     */
    private long connectTimeoutMillis = 10_000L;

    /**
     * 返回实时识别服务的 WebSocket 地址。
     */
    public String getWebSocketUrl() {
        return webSocketUrl;
    }

    /**
     * 设置实时识别服务地址，供后续会话连接使用。
     */
    public void setWebSocketUrl(String webSocketUrl) {
        if (StringUtil.noText(webSocketUrl)) {
            throw new IllegalArgumentException("webSocketUrl is empty.");
        }
        this.webSocketUrl = webSocketUrl;
    }

    /**
     * 返回连接实时识别服务时使用的超时时长，单位为毫秒。
     */
    public long getConnectTimeoutMillis() {
        return connectTimeoutMillis;
    }

    /**
     * 设置连接超时时长，单位为毫秒。
     */
    public void setConnectTimeoutMillis(long connectTimeoutMillis) {
        if (connectTimeoutMillis <= 0) {
            throw new IllegalArgumentException("connectTimeoutMillis must be positive.");
        }
        this.connectTimeoutMillis = connectTimeoutMillis;
    }
}
