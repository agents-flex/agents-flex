package com.agentsflex.core.model.threed;

/** Common asynchronous generation contract for 3D model providers. */
public interface ThreeDModel {
    ThreeDResponse generate(GenerateThreeDRequest request);
    ThreeDResponse getResult(String taskId);
    default ThreeDResponse generateAndWait(GenerateThreeDRequest request, long timeoutMillis, long pollIntervalMillis) {
        if (timeoutMillis <= 0 || pollIntervalMillis <= 0) throw new IllegalArgumentException("timeoutMillis and pollIntervalMillis must be greater than 0");
        ThreeDResponse response = generate(request);
        if (response == null || response.isError() || response.isTerminal()) return response;
        if (response.getTaskId() == null || response.getTaskId().trim().isEmpty()) return ThreeDResponse.error("3D provider did not return a task id");
        long deadline = System.currentTimeMillis() + timeoutMillis;
        while (System.currentTimeMillis() < deadline) {
            try {
                Thread.sleep(Math.min(pollIntervalMillis, Math.max(1L, deadline - System.currentTimeMillis())));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return ThreeDResponse.error("Interrupted while waiting for 3D task " + response.getTaskId());
            }
            response = getResult(response.getTaskId());
            if (response == null || response.isTerminal()) return response;
        }
        ThreeDResponse timeout = ThreeDResponse.error("Timed out waiting for 3D task " + response.getTaskId());
        timeout.setTaskId(response.getTaskId());
        timeout.setStatus(ThreeDTaskStatus.TIMED_OUT);
        return timeout;
    }
}
