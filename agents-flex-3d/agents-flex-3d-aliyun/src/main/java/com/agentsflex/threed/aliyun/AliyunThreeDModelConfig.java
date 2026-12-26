package com.agentsflex.threed.aliyun;

import com.agentsflex.core.model.threed.BaseThreeDConfig;

/**
 * 阿里云百炼 Model Studio Tripo 3D 接口配置。
 */
public class AliyunThreeDModelConfig extends BaseThreeDConfig {
    /**
     * 百炼业务空间 ID，用于构造对应地域的服务端点。
     */
    private String workspaceId;

    /**
     * 初始化百炼服务默认端点路径、模型和任务等待参数。
     */
    public AliyunThreeDModelConfig() {
        setProvider("aliyun");
        setRequestPath("/api/v1/services/aigc/video-generation/3d-generation");
        setQueryPath("/api/v1/tasks/{taskId}");
        setModel(AliyunThreeDModels.TRIPO_P1_0);
        setPollIntervalMillis(15_000L);
        setTimeoutMillis(10 * 60_000L);
    }

    /**
     * 返回百炼业务空间 ID。
     */
    public String getWorkspaceId() {
        return workspaceId;
    }

    /**
     * 设置业务空间 ID，并据此更新默认北京地域服务端点。
     */
    public void setWorkspaceId(String workspaceId) {
        this.workspaceId = workspaceId == null ? null : workspaceId.trim();
        if (this.workspaceId != null && !this.workspaceId.isEmpty()) {
            setEndpoint("https://" + this.workspaceId + ".cn-beijing.maas.aliyuncs.com");
        }
    }
}
