package com.agentsflex.threed.volcengine;

import com.agentsflex.core.model.threed.BaseThreeDConfig;

/**
 * 火山引擎 Ark 3D 异步生成任务的默认端点与轮询配置。
 */
public class VolcengineThreeDModelConfig extends BaseThreeDConfig {
    /**
     * 初始化 Ark Seed3D 模型、任务接口路径和默认等待策略。
     */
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
