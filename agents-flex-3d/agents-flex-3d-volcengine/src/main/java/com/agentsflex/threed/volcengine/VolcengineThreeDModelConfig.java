package com.agentsflex.threed.volcengine;

import com.agentsflex.core.model.threed.BaseThreeDConfig;

/** Configuration for Volcengine Ark 3D generation tasks. */
public class VolcengineThreeDModelConfig extends BaseThreeDConfig {
    public VolcengineThreeDModelConfig() {
        setProvider("volcengine");
        setEndpoint("https://ark.cn-beijing.volces.com");
        setRequestPath("/api/v3/contents/generations/tasks");
        setQueryPath("/api/v3/contents/generations/tasks/{taskId}");
        setModel(VolcengineThreeDModels.DOUBAO_SEED3D_2_0_260328);
        setPollIntervalMillis(5_000L);
        setTimeoutMillis(10 * 60_000L);
    }
}
