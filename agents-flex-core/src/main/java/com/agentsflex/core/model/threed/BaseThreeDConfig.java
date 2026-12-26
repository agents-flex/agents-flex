package com.agentsflex.core.model.threed;

import com.agentsflex.core.model.config.BaseModelConfig;

/** Common provider configuration for 3D generation models. */
public class BaseThreeDConfig extends BaseModelConfig {
    private String queryPath;
    private long pollIntervalMillis = 5_000L;
    private long timeoutMillis = 10 * 60_000L;

    public String getQueryPath() { return queryPath; }
    public void setQueryPath(String queryPath) { this.queryPath = queryPath; }
    public long getPollIntervalMillis() { return pollIntervalMillis; }
    public void setPollIntervalMillis(long pollIntervalMillis) { this.pollIntervalMillis = pollIntervalMillis; }
    public long getTimeoutMillis() { return timeoutMillis; }
    public void setTimeoutMillis(long timeoutMillis) { this.timeoutMillis = timeoutMillis; }
}
