package com.agentsflex.threed.tripo;

import com.agentsflex.core.model.threed.BaseThreeDConfig;

/**
 * Tripo 官方 API 配置。生成路径中的操作名由输入模式决定，查询和上传各用独立路径。
 */
public class TripoThreeDModelConfig extends BaseThreeDConfig {
    /**
     * 上传本地参考图片并获取 file_token 的相对路径。
     */
    private String uploadPath = "/v3/files";

    /**
     * 初始化官方 v3 端点及默认几何模型，沿用统一的轮询间隔和超时设置。
     */
    public TripoThreeDModelConfig() {
        setProvider("tripo");
        setEndpoint("https://openapi.tripo3d.ai");
        setRequestPath("/v3/generation/{operation}");
        setQueryPath("/v3/tasks/{taskId}");
        setModel(TripoThreeDModels.H3_5);
    }

    /**
     * 返回二进制图片上传路径，公开图片 URL 不经过此接口。
     */
    public String getUploadPath() {
        return uploadPath;
    }

    /**
     * 设置相对于服务端点的图片上传路径，供自建网关转发时使用。
     */
    public void setUploadPath(String uploadPath) {
        if (uploadPath == null || uploadPath.trim().isEmpty()) {
            throw new IllegalArgumentException("uploadPath must not be empty");
        }
        this.uploadPath = uploadPath.startsWith("/") ? uploadPath : "/" + uploadPath;
    }
}
