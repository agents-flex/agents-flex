package com.agentsflex.core.model.threed;

import com.agentsflex.core.util.Metadata;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Normalized task state and generated 3D assets. */
public class ThreeDResponse extends Metadata {
    private String taskId;
    private ThreeDTaskStatus status = ThreeDTaskStatus.UNKNOWN;
    private Integer progress;
    private List<ThreeDAsset> assets;
    private boolean error;
    private String errorCode;
    private String errorMessage;

    public static ThreeDResponse error(String message) { return error(null, message); }
    public static ThreeDResponse error(String code, String message) {
        ThreeDResponse response = new ThreeDResponse();
        response.status = ThreeDTaskStatus.FAILED;
        response.error = true;
        response.errorCode = code;
        response.errorMessage = message;
        return response;
    }
    public void addAsset(ThreeDAsset asset) {
        if (assets == null) assets = new ArrayList<>();
        assets.add(asset);
    }
    public List<ThreeDAsset> getAssets() { return assets == null ? Collections.<ThreeDAsset>emptyList() : Collections.unmodifiableList(assets); }
    public void setAssets(List<ThreeDAsset> assets) { this.assets = assets == null ? null : new ArrayList<>(assets); }
    public String getTaskId() { return taskId; }
    public void setTaskId(String taskId) { this.taskId = taskId; }
    public ThreeDTaskStatus getStatus() { return status; }
    public void setStatus(ThreeDTaskStatus status) { this.status = status == null ? ThreeDTaskStatus.UNKNOWN : status; }
    public Integer getProgress() { return progress; }
    public void setProgress(Integer progress) { this.progress = progress; }
    public boolean isError() { return error; }
    public void setError(boolean error) { this.error = error; }
    public String getErrorCode() { return errorCode; }
    public void setErrorCode(String errorCode) { this.errorCode = errorCode; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    public boolean isTerminal() { return status.isTerminal(); }
}
