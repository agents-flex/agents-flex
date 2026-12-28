package com.agentsflex.video.haryai;

import com.agentsflex.core.model.video.VideoGenerationMode;
import com.agentsflex.video.volcengine.VolcengineVideoModelConfig;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * HaryAI 视频模型配置。接口与火山引擎方舟的视频任务接口格式相同，只有地址、Key 和模型不同。
 */
public class HaryAIVideoModelConfig extends VolcengineVideoModelConfig {
    private static final List<String> ASPECT_RATIOS = Arrays.asList(
        "16:9", "4:3", "1:1", "3:4", "9:16", "21:9", "adaptive"
    );
    private static final List<VideoGenerationMode> MODES = Arrays.asList(
        VideoGenerationMode.TEXT_TO_VIDEO,
        VideoGenerationMode.FIRST_FRAME,
        VideoGenerationMode.FIRST_LAST_FRAME,
        VideoGenerationMode.REFERENCE_IMAGES
    );
    private static final List<Integer> UP_TO_15_SECONDS = durations(15);
    private static final List<Integer> UP_TO_30_SECONDS = durations(30);

    public HaryAIVideoModelConfig() {
        setProvider("haryai");
        setEndpoint("https://api.haryai.com");
        setSupportVideoToVideo(false);
        setSupportAudioInput(false);
        setSupportCameraFixed(false);
        setModel(HaryAIVideoModels.SEEDANCE_2_6_FLASH);
    }

    @Override
    public void setModel(String model) {
        super.setModel(model);
        setSupportedResolutions(getSupportedResolutions(model));
        setSupportedAspectRatios(ASPECT_RATIOS);
        setSupportedDurations(getSupportedDurations(model));
        setSupportedGenerationModes(MODES);
        setSupportAudioGeneration(true);
    }

    @Override
    public List<VideoGenerationMode> getSupportedGenerationModes(String model) {
        return MODES;
    }

    /**
     * 未列出的模型返回 null，由服务端校验。
     */
    @Override
    public List<String> getSupportedResolutions(String model) {
        if (model == null) return null;
        switch (model) {
            case HaryAIVideoModels.SEEDANCE_2_6:
                return Arrays.asList("720p", "1080p");
            case HaryAIVideoModels.SEEDANCE_2_6_FLASH:
            case HaryAIVideoModels.SEEDANCE_2_5:
            case HaryAIVideoModels.SEEDANCE_2_0:
                return Arrays.asList("480p", "720p", "1080p");
            case HaryAIVideoModels.SEEDANCE_2_5_FLASH:
            case HaryAIVideoModels.SEEDANCE_2_0_FAST:
            case HaryAIVideoModels.SEEDANCE_2_0_MINI:
                return Arrays.asList("480p", "720p");
            default:
                return null;
        }
    }

    @Override
    public List<String> getSupportedAspectRatios(String model) {
        return ASPECT_RATIOS;
    }

    @Override
    public List<Integer> getSupportedDurations(String model) {
        if (model == null) return null;
        switch (model) {
            case HaryAIVideoModels.SEEDANCE_2_6:
            case HaryAIVideoModels.SEEDANCE_2_6_FLASH:
            case HaryAIVideoModels.SEEDANCE_2_5:
            case HaryAIVideoModels.SEEDANCE_2_5_FLASH:
                return UP_TO_30_SECONDS;
            case HaryAIVideoModels.SEEDANCE_2_0:
            case HaryAIVideoModels.SEEDANCE_2_0_FAST:
            case HaryAIVideoModels.SEEDANCE_2_0_MINI:
                return UP_TO_15_SECONDS;
            default:
                return null;
        }
    }

    @Override
    public Boolean getSupportAudioGeneration(String model) {
        return true;
    }

    private static List<Integer> durations(int max) {
        List<Integer> durations = new ArrayList<>();
        durations.add(-1);
        for (int seconds = 4; seconds <= max; seconds++) durations.add(seconds);
        return durations;
    }
}
