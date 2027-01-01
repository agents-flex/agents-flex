package com.agentsflex.image.pixelrouter;

import com.agentsflex.core.model.image.BaseImageConfig;

public class PixelRouterImageModelConfig extends BaseImageConfig {
    public PixelRouterImageModelConfig() {
        setProvider("pixelrouter");
        setEndpoint("https://pixelrouter.ai");
        setRequestPath("/v1/generations");
        setModel("auto");
        setSupportTextToImage(true);
        setMaxInputImages(0);
        setMaxOutputImages(1);
    }
}
