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
package com.agentsflex.audio.telnyx;

public class TelnyxTextToSpeechConfig extends BaseTelnyxConfig {

    /**
     * Voice used when the request does not set one, in the form {@code Telnyx.<model>.<voice>}.
     * {@code GET /v2/text-to-speech/voices} lists the available ids.
     */
    private String voice = "Telnyx.Ultra.00967b2f-88a6-4a31-8153-110a92134b9f";

    public String getVoice() {
        return voice;
    }

    public void setVoice(String voice) {
        this.voice = voice;
    }
}
