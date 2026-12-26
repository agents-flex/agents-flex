package com.agentsflex.core.model.threed;

/**
 * 归一化后的异步 3D 生成任务生命周期状态。
 */
public enum ThreeDTaskStatus {
    /**
     * 请求已提交，服务端尚未确认进入队列。
     */
    SUBMITTED,
    /**
     * 任务已进入服务端队列，等待执行。
     */
    QUEUED,
    /**
     * 任务正在生成中。
     */
    RUNNING,
    /**
     * 任务已成功完成。
     */
    SUCCEEDED,
    /**
     * 任务执行失败。
     */
    FAILED,
    /**
     * 任务已被取消。
     */
    CANCELED,
    /**
     * 本地等待超时，任务服务端状态可能仍在变化。
     */
    TIMED_OUT,
    /**
     * 服务商返回的状态无法映射到已知状态。
     */
    UNKNOWN;

    /**
     * 判断当前状态是否为任务终态。
     */
    public boolean isTerminal() {
        return this == SUCCEEDED || this == FAILED || this == CANCELED || this == TIMED_OUT;
    }
}
