package com.agentsflex.threed.tencent.tokenhub;

import com.agentsflex.core.model.threed.BaseThreeDConfig;

/**
 * 腾讯 TokenHub 混元 3D API 的默认端点与轮询配置。
 */
public class TencentTokenHubThreeDModelConfig extends BaseThreeDConfig {
    /**
     * 初始化 TokenHub 混元 3D 模型、任务接口路径和默认等待策略。
     */
    public TencentTokenHubThreeDModelConfig() {
        setProvider("tencent-tokenhub");
        setEndpoint("https://tokenhub.tencentmaas.com");
        setRequestPath("/v1/api/3d/submit");
        setQueryPath("/v1/api/3d/query");
        setModel(TencentTokenHubThreeDModels.HY_3D_3_6);
        setPollIntervalMillis(5_000L);
        setTimeoutMillis(10 * 60_000L);
    }
}
