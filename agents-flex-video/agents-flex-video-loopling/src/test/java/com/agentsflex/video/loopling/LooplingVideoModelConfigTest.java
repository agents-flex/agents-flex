package com.agentsflex.video.loopling;

import com.agentsflex.core.model.video.VideoGenerationMode;
import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.*;

public class LooplingVideoModelConfigTest {
    @Test
    public void shouldFollowSelectedModelCapabilities() {
        LooplingVideoModelConfig config = new LooplingVideoModelConfig();
        assertEquals("https://loopling.ai/v1/video/generations", config.getFullUrl());
        assertEquals(Arrays.asList("480p", "720p", "1080p", "4k"), config.getSupportedResolutions());
        assertTrue(config.isSupportFirstLastFrame());

        config.setModel(LooplingVideoModels.PIXVERSE_V7);
        assertTrue(config.isSupportImageToVideo());
        assertFalse(config.isSupportFirstLastFrame());
        assertTrue(config.getSupportedDurations().contains(60));
        assertTrue(config.getSupportedAspectRatios().contains("3:2"));

        assertEquals(Arrays.asList(VideoGenerationMode.TEXT_TO_VIDEO, VideoGenerationMode.REFERENCE_IMAGES),
            config.getSupportedGenerationModes(LooplingVideoModels.MAGI_2));
        assertNull(config.getSupportedGenerationModes("future-model"));
        config.setModel("future-model");
        assertNull(config.getSupportedResolutions());
    }
}
