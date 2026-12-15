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
 * 火山引擎大模型流式语音识别SAUC v3配置。
 */
public class VolcStreamingSpeechToTextConfig extends BaseVolcConfig {


    public static final String DEFAULT_WEB_SOCKET_URL = "wss://openspeech.bytedance.com/api/v3/sauc/bigmodel_async";

    public static final String DEFAULT_RESOURCE_ID = "volc.bigasr.sauc.duration";

    private String webSocketUrl = DEFAULT_WEB_SOCKET_URL;
    private String resourceId = DEFAULT_RESOURCE_ID;


    private String appKey;

    private String accessKey;

    private long connectTimeoutMillis = 10_000L;

    public String getWebSocketUrl() {
        return webSocketUrl;
    }

    public void setWebSocketUrl(String webSocketUrl) {
        if (StringUtil.noText(webSocketUrl)) {
            throw new IllegalArgumentException("webSocketUrl is empty.");
        }
        this.webSocketUrl = webSocketUrl;
    }

    public String getResourceId() {
        return resourceId;
    }

    public void setResourceId(String resourceId) {
        if (StringUtil.noText(resourceId)) {
            throw new IllegalArgumentException("resourceId is empty.");
        }
        this.resourceId = resourceId;
    }

    public String getAppKey() {
        return appKey;
    }

    public void setAppKey(String appKey) {
        this.appKey = appKey;
    }

    public String getAccessKey() {
        return accessKey;
    }

    public void setAccessKey(String accessKey) {
        this.accessKey = accessKey;
    }

    public long getConnectTimeoutMillis() {
        return connectTimeoutMillis;
    }

    public void setConnectTimeoutMillis(long connectTimeoutMillis) {
        this.connectTimeoutMillis = connectTimeoutMillis;
    }
}
