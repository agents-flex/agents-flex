package com.agentsflex.core.model.threed;

import com.agentsflex.core.util.Metadata;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 归一化后的任务状态、生成资产及错误信息。
 */
public class ThreeDResponse extends Metadata {
    /**
     * 服务商分配的异步任务编号。
     */
    private String taskId;

    /**
     * 归一化后的任务状态，默认值为未知。
     */
    private ThreeDTaskStatus status = ThreeDTaskStatus.UNKNOWN;

    /**
     * 服务商返回的任务进度百分比，可能为空。
     */
    private Integer progress;

    /**
     * 已生成或可下载的模型资产列表。
     */
    private List<ThreeDAsset> assets;

    /**
     * 当前响应是否代表请求或任务失败。
     */
    private boolean error;

    /**
     * 服务商错误码或框架归一化错误码。
     */
    private String errorCode;

    /**
     * 面向调用方的错误说明。
     */
    private String errorMessage;

    /**
     * 创建带有错误说明的失败响应。
     */
    public static ThreeDResponse error(String message) {
        return error(null, message);
    }

    /**
     * 创建同时包含错误码和错误说明的失败响应。
     */
    public static ThreeDResponse error(String code, String message) {
        ThreeDResponse response = new ThreeDResponse();
        response.status = ThreeDTaskStatus.FAILED;
        response.error = true;
        response.errorCode = code;
        response.errorMessage = message;
        return response;
    }

    /**
     * 向响应追加一个生成资产。
     */
    public void addAsset(ThreeDAsset asset) {
        if (assets == null) assets = new ArrayList<>();
        assets.add(asset);
    }

    /**
     * 返回不可修改的资产列表；尚无资产时返回空列表。
     */
    public List<ThreeDAsset> getAssets() {
        return assets == null
            ? Collections.<ThreeDAsset>emptyList()
            : Collections.unmodifiableList(assets);
    }

    /**
     * 复制并设置生成资产列表，传入 {@code null} 表示清空列表。
     */
    public void setAssets(List<ThreeDAsset> assets) {
        this.assets = assets == null ? null : new ArrayList<>(assets);
    }

    /**
     * 返回服务商任务编号。
     */
    public String getTaskId() {
        return taskId;
    }

    /**
     * 设置服务商任务编号。
     */
    public void setTaskId(String taskId) {
        this.taskId = taskId;
    }

    /**
     * 返回归一化后的任务状态。
     */
    public ThreeDTaskStatus getStatus() {
        return status;
    }

    /**
     * 设置任务状态；传入 {@code null} 时归一化为未知状态。
     */
    public void setStatus(ThreeDTaskStatus status) {
        this.status = status == null ? ThreeDTaskStatus.UNKNOWN : status;
    }

    /**
     * 返回服务商报告的完成百分比，可能为空。
     */
    public Integer getProgress() {
        return progress;
    }

    /**
     * 设置服务商报告的完成百分比。
     */
    public void setProgress(Integer progress) {
        this.progress = progress;
    }

    /**
     * 判断响应是否标记为错误。
     */
    public boolean isError() {
        return error;
    }

    /**
     * 设置响应错误标记。
     */
    public void setError(boolean error) {
        this.error = error;
    }

    /**
     * 返回错误码。
     */
    public String getErrorCode() {
        return errorCode;
    }

    /**
     * 设置错误码。
     */
    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }

    /**
     * 返回面向调用方的错误说明。
     */
    public String getErrorMessage() {
        return errorMessage;
    }

    /**
     * 设置面向调用方的错误说明。
     */
    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    /**
     * 判断任务状态是否已经进入成功、失败、取消或超时等终态。
     */
    public boolean isTerminal() {
        return status.isTerminal();
    }
}
