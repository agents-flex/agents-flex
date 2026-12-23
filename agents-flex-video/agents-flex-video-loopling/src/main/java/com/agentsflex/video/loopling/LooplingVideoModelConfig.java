package com.agentsflex.video.loopling;

import com.agentsflex.core.model.video.BaseVideoConfig;
import com.agentsflex.core.model.video.VideoGenerationMode;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * loopling 视频模型配置。
 * <p>
 * 各模型的能力取自公开的模型列表 {@code GET https://loopling.ai/v1/models}。未列出的模型不做本地校验，由服务端判断。
 */
public class LooplingVideoModelConfig extends BaseVideoConfig {
    /**
     * 唯一允许的服务地址。模型拒绝向其他地址发送 API Key。
     */
    static final String ENDPOINT = "https://loopling.ai/v1";

    private static final String RATIOS = "21:9 16:9 4:3 1:1 3:4 9:16";
    private static final String RATIOS_ADAPTIVE = RATIOS + " adaptive";
    private static final Map<String, Capability> CAPABILITIES = new HashMap<>();

    static {
        // 模型、分辨率、宽高比、最短与最长秒数、可用的首尾帧数量（1 表示仅首帧）、参考图片数量
        add(LooplingVideoModels.PIXVERSE_V7, "480p 720p 1080p 2k",
            "21:9 16:9 3:2 4:3 1:1 3:4 2:3 9:16 adaptive", 4, 60, 1, 30);
        add(LooplingVideoModels.OMNI_1_2_FLASH, "720p 1080p 4k", "16:9 9:16", 3, 15, 2, 6);
        add(LooplingVideoModels.SEEDANCE_2_6, "720p 1080p 4k", RATIOS_ADAPTIVE, 4, 30, 2, 30);
        add(LooplingVideoModels.SEEDANCE_2_6_FLASH, "480p 720p 1080p", RATIOS_ADAPTIVE, 4, 30, 2, 10);
        add(LooplingVideoModels.KLING_4_5, "480p 1080p", RATIOS, 3, 45, 2, 0);
        add(LooplingVideoModels.KLING_4_0, "720p 1080p", "21:9 16:9 1:1 9:16 adaptive", 4, 30, 2, 10);
        add(LooplingVideoModels.SEEDANCE_2_0_MINI, "480p 720p", RATIOS_ADAPTIVE, 4, 15, 2, 9);
        add(LooplingVideoModels.HAPPYWAN, "480p 720p 1080p", RATIOS_ADAPTIVE, 2, 45, 2, 50);
        add(LooplingVideoModels.MAGI_2, "1080p", RATIOS, 4, 30, 0, 10);
        add(LooplingVideoModels.SEEDANCE_2_5_FLASH, "480p 720p", RATIOS_ADAPTIVE, 4, 30, 2, 10);
        add(LooplingVideoModels.SEEDANCE_2_5, "480p 720p 1080p 4k", RATIOS_ADAPTIVE, 4, 30, 2, 30);
        add(LooplingVideoModels.SEEDANCE_2_0, "480p 720p 1080p 4k", RATIOS_ADAPTIVE, 4, 15, 2, 9);
        add(LooplingVideoModels.SEEDANCE_2_0_FAST, "480p 720p", RATIOS_ADAPTIVE, 4, 15, 2, 9);
    }

    public LooplingVideoModelConfig() {
        setProvider("loopling");
        setEndpoint(ENDPOINT);
        setRequestPath("/video/generations");
        setQueryPath("/video/generations/{taskId}");
        setSupportSeed(true);
        // 0 表示跟随服务端返回的 deadline_at，见 LooplingVideoModel#generateAndWait
        setTimeoutMillis(0);
        setModel(LooplingVideoModels.SEEDANCE_2_5);
    }

    @Override
    public void setModel(String model) {
        super.setModel(model);
        Capability capability = CAPABILITIES.get(getModel());
        setSupportedResolutions(capability == null ? null : capability.resolutions);
        setSupportedAspectRatios(capability == null ? null : capability.aspectRatios);
        setSupportedDurations(capability == null ? null : capability.durations);
        setSupportedGenerationModes(capability == null ? null : capability.modes);
        setMaxReferenceImages(capability == null ? null : capability.referenceImages);
        setSupportAudioGeneration(capability == null ? null : true);
    }

    @Override
    public List<String> getSupportedResolutions(String model) {
        Capability capability = CAPABILITIES.get(model);
        return capability == null ? null : capability.resolutions;
    }

    @Override
    public List<String> getSupportedAspectRatios(String model) {
        Capability capability = CAPABILITIES.get(model);
        return capability == null ? null : capability.aspectRatios;
    }

    @Override
    public List<Integer> getSupportedDurations(String model) {
        Capability capability = CAPABILITIES.get(model);
        return capability == null ? null : capability.durations;
    }

    @Override
    public List<VideoGenerationMode> getSupportedGenerationModes(String model) {
        Capability capability = CAPABILITIES.get(model);
        return capability == null ? null : capability.modes;
    }

    @Override
    public Boolean getSupportAudioGeneration(String model) {
        return CAPABILITIES.containsKey(model) ? true : null;
    }

    private static void add(String model, String resolutions, String aspectRatios, int minSeconds, int maxSeconds,
                            int frames, int referenceImages) {
        CAPABILITIES.put(model, new Capability(resolutions, aspectRatios, minSeconds, maxSeconds,
            frames, referenceImages));
    }

    private static final class Capability {
        private final List<String> resolutions;
        private final List<String> aspectRatios;
        private final List<Integer> durations = new ArrayList<>();
        private final List<VideoGenerationMode> modes = new ArrayList<>();
        private final int referenceImages;

        private Capability(String resolutions, String aspectRatios, int minSeconds, int maxSeconds,
                           int frames, int referenceImages) {
            this.resolutions = Arrays.asList(resolutions.split(" "));
            this.aspectRatios = Arrays.asList(aspectRatios.split(" "));
            this.referenceImages = referenceImages;
            for (int seconds = minSeconds; seconds <= maxSeconds; seconds++) durations.add(seconds);
            modes.add(VideoGenerationMode.TEXT_TO_VIDEO);
            if (frames >= 1) modes.add(VideoGenerationMode.FIRST_FRAME);
            if (frames >= 2) modes.add(VideoGenerationMode.FIRST_LAST_FRAME);
            if (referenceImages > 0) modes.add(VideoGenerationMode.REFERENCE_IMAGES);
        }
    }
}
