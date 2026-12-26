package com.agentsflex.threed.meshy;

import com.agentsflex.core.model.threed.BaseThreeDConfig;

/**
 * Meshy 3D API 的连接参数和默认任务设置。
 */
public class MeshyThreeDModelConfig extends BaseThreeDConfig {
    /**
     * 纹理生成阶段采用的 Meshy 模型版本标识。
     */
    private String textureModel = MeshyThreeDModels.LATEST;

    /**
     * 初始化 Meshy API 端点、模型及异步任务查询路径。
     */
    public MeshyThreeDModelConfig() {
        setProvider("meshy");
        setEndpoint("https://api.meshy.ai");
        setRequestPath("/openapi/v2/text-to-3d");
        setQueryPath("/openapi/v2/tasks/{taskId}");
        setModel(MeshyThreeDModels.LATEST);
        setPollIntervalMillis(5_000L);
        setTimeoutMillis(10 * 60_000L);
    }

    /**
     * 返回纹理生成阶段使用的模型版本。
     */
    public String getTextureModel() {
        return textureModel;
    }

    /**
     * 设置纹理生成阶段使用的模型版本。
     */
    public void setTextureModel(String textureModel) {
        this.textureModel = textureModel;
    }
}
