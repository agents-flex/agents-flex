package com.agentsflex.core.model.threed;

import com.agentsflex.core.model.config.BaseModelConfig;

/**
 * 3D 模型服务商通用配置，定义异步任务查询与等待策略。
 */
public class BaseThreeDConfig extends BaseModelConfig {
    /**
     * 服务商查询任务状态时使用的请求路径，路径中的 {@code {taskId}} 会被替换为任务编号。
     */
    private String queryPath;

    /**
     * {@code generateAndWait} 两次查询之间的等待时长，单位为毫秒。
     */
    private long pollIntervalMillis = 5_000L;

    /**
     * {@code generateAndWait} 等待任务完成的最长时长，单位为毫秒。
     */
    private long timeoutMillis = 10 * 60_000L;

    /**
     * 返回查询异步任务状态的相对路径。
     */
    public String getQueryPath() {
        return queryPath;
    }

    /**
     * 设置查询异步任务状态的相对路径。
     */
    public void setQueryPath(String queryPath) {
        this.queryPath = queryPath;
    }

    /**
     * 返回轮询间隔，单位为毫秒。
     */
    public long getPollIntervalMillis() {
        return pollIntervalMillis;
    }

    /**
     * 设置轮询间隔，必须为正数，单位为毫秒。
     */
    public void setPollIntervalMillis(long pollIntervalMillis) {
        this.pollIntervalMillis = pollIntervalMillis;
    }

    /**
     * 返回等待任务完成的最长时长，单位为毫秒。
     */
    public long getTimeoutMillis() {
        return timeoutMillis;
    }

    /**
     * 设置等待任务完成的最长时长，必须为正数，单位为毫秒。
     */
    public void setTimeoutMillis(long timeoutMillis) {
        this.timeoutMillis = timeoutMillis;
    }
}
