package com.agentsflex.audio.volc;

import org.junit.Assert;
import org.junit.Test;

import java.util.Map;

public class VolcSpeechToTextModelTest {

    @Test
    public void diarizationUsesTheMeetingSpeakerModel() {
        Map<String, Object> options = VolcSpeechToTextModel.requestOptions(true);

        Assert.assertEquals("bigmodel", options.get("model_name"));
        Assert.assertEquals(true, options.get("show_utterances"));
        Assert.assertEquals(true, options.get("enable_speaker_info"));
        Assert.assertEquals("300", options.get("ssd_version"));
    }

    @Test
    public void diarizationModelIsOmittedWhenNotRequested() {
        Map<String, Object> options = VolcSpeechToTextModel.requestOptions(false);

        Assert.assertEquals(false, options.get("enable_speaker_info"));
        Assert.assertFalse(options.containsKey("ssd_version"));
    }
}
