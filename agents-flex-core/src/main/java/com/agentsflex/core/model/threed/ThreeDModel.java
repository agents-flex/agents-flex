package com.agentsflex.core.model.threed;

/**
 * 3D 模型服务商统一接口，提供任务提交、状态查询和同步等待能力。
 */
public interface ThreeDModel {
    /**
     * 提交 3D 生成任务并返回任务编号、当前状态或服务商错误。
     */
    ThreeDResponse generate(GenerateThreeDRequest request);

    /**
     * 根据服务商任务编号查询当前生成状态及已生成资产。
     */
    ThreeDResponse getResult(String taskId);

    /**
     * 提交生成任务并按指定间隔轮询至终态或超时。 中断等待时会恢复线程的中断标记并返回错误响应。
     */
    default ThreeDResponse generateAndWait(
        GenerateThreeDRequest request, long timeoutMillis, long pollIntervalMillis) {
        if (timeoutMillis <= 0 || pollIntervalMillis <= 0)
            throw new IllegalArgumentException(
                "timeoutMillis and pollIntervalMillis must be greater than 0");
        // 先提交任务；若服务商直接返回终态或错误，则无需继续轮询。
        ThreeDResponse response = generate(request);
        if (response == null || response.isError() || response.isTerminal()) return response;
        if (response.getTaskId() == null || response.getTaskId().trim().isEmpty())
            return ThreeDResponse.error("3D provider did not return a task id");
        // 使用绝对截止时间，避免每次请求耗时导致总等待时长无限延长。
        long deadline = System.currentTimeMillis() + timeoutMillis;
        while (System.currentTimeMillis() < deadline) {
            try {
                Thread.sleep(
                    Math.min(pollIntervalMillis, Math.max(1L, deadline - System.currentTimeMillis())));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return ThreeDResponse.error(
                    "Interrupted while waiting for 3D task " + response.getTaskId());
            }
            // 每轮等待后查询同一任务，收到终态响应时立即结束。
            response = getResult(response.getTaskId());
            if (response == null || response.isTerminal()) return response;
        }
        ThreeDResponse timeout =
            ThreeDResponse.error("Timed out waiting for 3D task " + response.getTaskId());
        timeout.setTaskId(response.getTaskId());
        timeout.setStatus(ThreeDTaskStatus.TIMED_OUT);
        return timeout;
    }
}
