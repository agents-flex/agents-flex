package com.agentsflex.threed.gitee;

import com.agentsflex.core.model.threed.BaseThreeDConfig;

/**
 * Gitee AI 模力方舟异步图生 3D API 配置。
 */
public class GiteeThreeDModelConfig extends BaseThreeDConfig {
    /**
     * 初始化官方异步图生 3D 接口、任务查询路径和默认模型。
     */
    public GiteeThreeDModelConfig() {
        setProvider("gitee");
        setEndpoint("https://api.moark.com");
        setRequestPath("/v1/async/image-to-3d");
        setQueryPath("/v1/task/{taskId}");
        setModel(GiteeThreeDModels.HUNYUAN_3D_2);
        setPollIntervalMillis(10_000L);
        setTimeoutMillis(30 * 60_000L);
    }
}
