package com.agentsflex.audio.volc;

import org.junit.Assert;
import org.junit.Test;

import java.util.Map;

/**
 * 火山引擎非流式识别请求测试，验证说话人区分选项的请求映射。
 */
public class VolcSpeechToTextModelTest {

    /**
     * 验证启用说话人区分时，请求使用会议场景对应的服务模型参数。
     */
    @Test
    public void diarizationUsesTheMeetingSpeakerModel() {
        Map<String, Object> options = VolcSpeechToTextModel.requestOptions(true);

        Assert.assertEquals("bigmodel", options.get("model_name"));
        Assert.assertEquals(true, options.get("show_utterances"));
        Assert.assertEquals(true, options.get("enable_speaker_info"));
        Assert.assertEquals("300", options.get("ssd_version"));
    }

    /**
     * 验证未启用说话人区分时，请求不会附带专用说话人分离参数。
     */
    @Test
    public void diarizationModelIsOmittedWhenNotRequested() {
        Map<String, Object> options = VolcSpeechToTextModel.requestOptions(false);

        Assert.assertEquals(false, options.get("enable_speaker_info"));
        Assert.assertFalse(options.containsKey("ssd_version"));
    }
}
