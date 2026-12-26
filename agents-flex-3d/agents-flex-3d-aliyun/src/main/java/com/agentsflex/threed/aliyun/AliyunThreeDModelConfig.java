package com.agentsflex.threed.aliyun;

import com.agentsflex.core.model.threed.BaseThreeDConfig;

/** Configuration for Alibaba Cloud Model Studio Tripo 3D API. */
public class AliyunThreeDModelConfig extends BaseThreeDConfig {
    private String workspaceId;

    public AliyunThreeDModelConfig() {
        setProvider("aliyun");
        setRequestPath("/api/v1/services/aigc/video-generation/3d-generation");
        setQueryPath("/api/v1/tasks/{taskId}");
        setModel(AliyunThreeDModels.TRIPO_P1_0);
        setPollIntervalMillis(15_000L);
        setTimeoutMillis(10 * 60_000L);
    }

    public String getWorkspaceId() { return workspaceId; }
    public void setWorkspaceId(String workspaceId) {
        this.workspaceId = workspaceId == null ? null : workspaceId.trim();
        if (this.workspaceId != null && !this.workspaceId.isEmpty()) {
            setEndpoint("https://" + this.workspaceId + ".cn-beijing.maas.aliyuncs.com");
        }
    }
}
