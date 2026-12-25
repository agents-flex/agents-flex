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

import com.agentsflex.core.audio.stt.SpeechToTextRequest;
import com.agentsflex.core.audio.stt.SpeechToTextResponse;
import com.agentsflex.core.audio.tts.TextToSpeechRequest;
import com.agentsflex.core.audio.tts.TextToSpeechResponse;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.ByteArrayInputStream;

/**
 * Synthesizes a sentence and transcribes it again. Needs {@code TELNYX_API_KEY}.
 */
public class TelnyxAudioLiveIntegrationTest {

    @BeforeClass
    public static void requireLiveProviderAccess() {
        Assume.assumeTrue("Set -Dagentsflex.integration=true to run live provider tests",
            Boolean.getBoolean("agentsflex.integration"));
    }

    @Test
    public void testTextToSpeechAndBack() {
        TelnyxTextToSpeechConfig ttsConfig = new TelnyxTextToSpeechConfig();
        ttsConfig.setApiKey(System.getenv("TELNYX_API_KEY"));
        TextToSpeechResponse speech = new TelnyxTextToSpeechModel(ttsConfig)
            .tts(new TextToSpeechRequest("The weather is nice today."));
        Assert.assertTrue(speech.getMessage(), speech.isSuccess());

        TelnyxSpeechToTextConfig sttConfig = new TelnyxSpeechToTextConfig();
        sttConfig.setApiKey(System.getenv("TELNYX_API_KEY"));
        SpeechToTextRequest request = new SpeechToTextRequest();
        request.setAudioStream(new ByteArrayInputStream(speech.getResults().get(0)));
        SpeechToTextResponse text = new TelnyxSpeechToTextModel(sttConfig).stt(request);

        Assert.assertTrue(text.getMessage(), text.isSuccess());
        Assert.assertTrue(text.getTranscript(), text.getTranscript().toLowerCase().contains("weather"));
    }
}
