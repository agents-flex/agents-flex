package com.agentsflex.core.model.threed;

/** Normalized lifecycle of an asynchronous 3D generation task. */
public enum ThreeDTaskStatus {
    SUBMITTED, QUEUED, RUNNING, SUCCEEDED, FAILED, CANCELED, TIMED_OUT, UNKNOWN;

    public boolean isTerminal() {
        return this == SUCCEEDED || this == FAILED || this == CANCELED || this == TIMED_OUT;
    }
}
