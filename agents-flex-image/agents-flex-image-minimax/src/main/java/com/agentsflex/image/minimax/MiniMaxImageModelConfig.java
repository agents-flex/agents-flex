package com.agentsflex.image.minimax;

import com.agentsflex.core.model.image.BaseImageConfig;

public class MiniMaxImageModelConfig extends BaseImageConfig {
    public static final String GLOBAL_ENDPOINT = "https://api.minimax.io";
    public static final String CHINA_ENDPOINT = "https://api.minimax.cn";
    public static final String H3_IMAGE = "MiniMax-H3-Image";
    public static final String H3_IMAGE_HIGHSPEED = "MiniMax-H3-Image-Highspeed";

    public MiniMaxImageModelConfig() {
        setProvider("minimax");
        setEndpoint(GLOBAL_ENDPOINT);
        setRequestPath("/v1/images/generations");
        setModel(H3_IMAGE);
        setSupportTextToImage(true);
        setSupportPromptExtend(true);
        setSupportMultipleOutputImages(true);
        setMaxInputImages(0);
        setMaxOutputImages(10);
    }

    @Override
    public void setEndpoint(String endpoint) {
        super.setEndpoint(endpoint);
        setSupportWatermark(CHINA_ENDPOINT.equalsIgnoreCase(getEndpoint()));
    }
}
