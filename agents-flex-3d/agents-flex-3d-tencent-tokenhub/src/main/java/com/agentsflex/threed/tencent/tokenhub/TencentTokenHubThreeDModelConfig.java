package com.agentsflex.threed.tencent.tokenhub;

import com.agentsflex.core.model.threed.BaseThreeDConfig;

/** Configuration for Tencent TokenHub Hy3D APIs. */
public class TencentTokenHubThreeDModelConfig extends BaseThreeDConfig {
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
