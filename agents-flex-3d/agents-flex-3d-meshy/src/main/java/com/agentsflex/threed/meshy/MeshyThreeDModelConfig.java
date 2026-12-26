package com.agentsflex.threed.meshy;

import com.agentsflex.core.model.threed.BaseThreeDConfig;

/** Configuration for Meshy v2 text/image-to-3D generation. */
public class MeshyThreeDModelConfig extends BaseThreeDConfig {
    private String textureModel = MeshyThreeDModels.LATEST;
    public MeshyThreeDModelConfig() {
        setProvider("meshy");
        setEndpoint("https://api.meshy.ai");
        setRequestPath("/openapi/v2/text-to-3d");
        setQueryPath("/openapi/v2/tasks/{taskId}");
        setModel(MeshyThreeDModels.LATEST);
        setPollIntervalMillis(5_000L);
        setTimeoutMillis(10 * 60_000L);
    }

    public String getTextureModel() { return textureModel; }
    public void setTextureModel(String textureModel) { this.textureModel = textureModel; }
}
