/*
 *  Copyright (c) 2023-2026, Agents-Flex (fuhai999@gmail.com).
 *  <p>
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *  <p>
 *  http://www.apache.org/licenses/LICENSE-2.0
 *  <p>
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */
package com.agentsflex.asynctask.handler;

import com.agentsflex.asynctask.AsyncTaskStatus;
import com.agentsflex.asynctask.TaskQueryContext;
import com.agentsflex.asynctask.TaskQueryParams;
import com.agentsflex.asynctask.TaskQueryResult;
import com.agentsflex.asynctask.TaskSubmitContext;
import com.agentsflex.asynctask.TaskSubmitResult;
import com.agentsflex.core.model.image.Image;
import com.agentsflex.core.model.threed.GenerateThreeDRequest;
import com.agentsflex.core.model.threed.ThreeDModel;
import com.agentsflex.core.model.threed.ThreeDResponse;
import com.agentsflex.core.model.threed.ThreeDTaskStatus;
import com.agentsflex.core.util.StringUtil;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;

/**
 * 将文生、单图和多视图 3D 模型接入持久化异步任务框架。
 *
 * <p>每次调用只提交或查询一次。Worker 负责调度、重试和跟踪超时。
 * 成功时保留完整的 {@link ThreeDResponse}，供业务方按需转存各格式的资产。</p>
 */
public class ThreeDAsyncTaskHandler implements AsyncTaskHandler<GenerateThreeDRequest> {
    /** 稳定且唯一的路由键，重启后必须仍指向同一服务商和账号。 */
    private final String key;

    /** 绑定凭据和查询端点的模型客户端，只驻留在 Worker 进程中。 */
    private final ThreeDModel model;

    /**
     * 创建一个绑定具体 3D 模型客户端的处理器。
     *
     * @param key   注册表中的唯一键，例如 {@code 3d:gitee}
     * @param model 负责生成和查询的服务商客户端
     */
    public ThreeDAsyncTaskHandler(String key, ThreeDModel model) {
        if (!StringUtil.hasText(key) || model == null) {
            throw new IllegalArgumentException("key and model are required");
        }
        this.key = key;
        this.model = model;
    }

    /** 返回提交时写入任务快照、供后续 Worker 恢复路由的键。 */
    @Override
    public String getKey() {
        return key;
    }

    /**
     * 在入库前检查所有参考图。文生任务无需图片，具体模型对视角和格式的限制由适配器处理。
     *
     * @param request 需要跨进程恢复的生成请求
     * @throws IllegalArgumentException 请求为空或参考图无法通过独立的远程地址恢复
     */
    @Override
    public void validateSubmitParams(GenerateThreeDRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("3D request is required");
        }
        validateImage(request.getReferenceImage(), "referenceImage");
        List<Image> images = request.getReferenceImages();
        for (int i = 0; i < images.size(); i++) {
            validateImage(images.get(i), "referenceImages[" + i + "]");
        }
    }

    /** 保留多视图中的空占位。即使图片已设置 URL，也不能同时把字节缓存或 Base64 写入任务。 */
    private void validateImage(Image image, String field) {
        if (image == null) return;
        if (image.getBytes() != null || StringUtil.hasText(image.getB64Json()) || !isRemoteUrl(image.getUrl())) {
            throw new IllegalArgumentException("Persistent 3D task " + field
                + " requires an accessible HTTP(S) URL without binary or Base64 content.");
        }
    }

    /** 仅检查地址语法，不在任务创建线程下载图片，也不允许 URL 内嵌账号密码。 */
    private boolean isRemoteUrl(String value) {
        if (!StringUtil.hasText(value)) return false;
        try {
            URI uri = new URI(value);
            return ("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))
                && uri.getHost() != null && uri.getUserInfo() == null;
        } catch (URISyntaxException ignored) {
            return false;
        }
    }

    /**
     * 提交一次生成请求。同步完成时直接返回终态，异步受理时只保存远端任务编号供查询。
     *
     * @param request 已经通过入库校验的请求
     * @param context 框架任务的提交上下文
     * @return 包含状态、查询参数或最终结果的提交快照
     */
    @Override
    public TaskSubmitResult submit(GenerateThreeDRequest request, TaskSubmitContext context) {
        ThreeDResponse response = model.generate(request);
        // 无法确认是否已创建计费任务时，让 Worker 记录 SUBMIT_UNKNOWN，避免自动重提。
        if (response == null || (!response.isTerminal() && !StringUtil.hasText(response.getTaskId()))) {
            throw new IllegalStateException("3D provider returned no task id or terminal result");
        }
        TaskSubmitResult result = new TaskSubmitResult();
        result.setStatus(map(response.getStatus()));
        if (StringUtil.hasText(response.getTaskId())) {
            result.setQueryParams(new TaskQueryParams(response.getTaskId()));
        }
        if (response.getStatus() == ThreeDTaskStatus.SUCCEEDED) result.setResult(response);
        result.setErrorCode(response.getErrorCode());
        result.setErrorMessage(response.getErrorMessage());
        return result;
    }

    /**
     * 使用提交时的任务编号查询一次。单次请求编号不能替换原任务编号。
     *
     * @param params 任务持久化的查询参数
     * @param context 当前轮次的查询上下文
     * @return 供应商状态、错误详情或成功响应
     * @throws IllegalStateException 本次查询未取得可靠状态，由 Worker 的重试策略处理
     */
    @Override
    public TaskQueryResult query(TaskQueryParams params, TaskQueryContext context) {
        ThreeDResponse response = model.getResult(params.getExternalTaskId());
        if (response == null) throw new IllegalStateException("3D provider returned no query response");
        // 查询本身异常并不能证明远端生成失败。明确的失败、取消和超时则按终态处理。
        if (response.isError() && !response.isTerminal()) {
            throw new IllegalStateException("3D task query failed: " + response.getErrorCode()
                + ", " + response.getErrorMessage());
        }
        TaskQueryResult result = new TaskQueryResult();
        result.setStatus(map(response.getStatus()));
        result.setProviderStatus(response.getStatus().name());
        if (response.getStatus() == ThreeDTaskStatus.SUCCEEDED) result.setResult(response);
        result.setErrorCode(response.getErrorCode());
        result.setErrorMessage(response.getErrorMessage());
        return result;
    }

    /** 排队及未识别的非错误状态继续跟踪。本地等待超时不代表远端已取消。 */
    private AsyncTaskStatus map(ThreeDTaskStatus status) {
        switch (status) {
            case SUBMITTED:
                return AsyncTaskStatus.SUBMITTED;
            case SUCCEEDED:
                return AsyncTaskStatus.SUCCEEDED;
            case FAILED:
                return AsyncTaskStatus.FAILED;
            case CANCELED:
                return AsyncTaskStatus.CANCELED;
            case TIMED_OUT:
                return AsyncTaskStatus.TRACKING_TIMED_OUT;
            default:
                return AsyncTaskStatus.RUNNING;
        }
    }
}
