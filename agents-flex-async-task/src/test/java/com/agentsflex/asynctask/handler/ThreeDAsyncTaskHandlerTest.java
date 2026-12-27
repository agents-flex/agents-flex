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
import com.agentsflex.asynctask.TaskQueryParams;
import com.agentsflex.asynctask.TaskQueryResult;
import com.agentsflex.asynctask.TaskSubmitResult;
import com.agentsflex.core.model.image.Image;
import com.agentsflex.core.model.threed.GenerateThreeDRequest;
import com.agentsflex.core.model.threed.ThreeDAsset;
import com.agentsflex.core.model.threed.ThreeDModel;
import com.agentsflex.core.model.threed.ThreeDResponse;
import com.agentsflex.core.model.threed.ThreeDTaskStatus;
import org.junit.Test;

import static org.junit.Assert.*;

/** 用可控响应验证 3D 处理器的提交、查询和持久化边界。 */
public class ThreeDAsyncTaskHandlerTest {
    /** 模拟单次提交和单次查询，确保处理器不会自己轮询。 */
    private static class Model implements ThreeDModel {
        /** 创建任务时返回的响应。 */
        private ThreeDResponse submission;
        /** 查询任务时返回的响应。 */
        private ThreeDResponse query;
        /** 实际传递给供应商的请求。 */
        private GenerateThreeDRequest request;
        /** 本次查询收到的远端任务编号。 */
        private String queriedId;

        /** 记录原始请求并返回预置的受理结果。 */
        @Override
        public ThreeDResponse generate(GenerateThreeDRequest request) {
            this.request = request;
            return submission;
        }

        /** 记录查询编号并返回当前轮次的预置状态。 */
        @Override
        public ThreeDResponse getResult(String taskId) {
            queriedId = taskId;
            return query;
        }
    }

    /** 每个用例独享可控模型，避免状态相互影响。 */
    private final Model model = new Model();
    /** 通过真实处理器验证泛型路由和协议转换。 */
    private final ThreeDAsyncTaskHandler handler = new ThreeDAsyncTaskHandler("3d:test", model);

    /** 构造带指定任务编号的供应商响应。 */
    private ThreeDResponse response(ThreeDTaskStatus status, String id) {
        ThreeDResponse response = new ThreeDResponse();
        response.setStatus(status);
        response.setTaskId(id);
        return response;
    }

    /** 保留原始生成参数、提交返回的任务编号和全部模型资产。 */
    @Test
    public void submitsOnceAndReturnsCompleteResponse() {
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        request.setPrompt("wooden boat");
        model.submission = response(ThreeDTaskStatus.QUEUED, "job");
        model.query = response(ThreeDTaskStatus.SUCCEEDED, "job");
        model.query.addAsset(ThreeDAsset.ofUrl("https://example.com/boat.glb", "glb"));
        assertEquals("3d:test", handler.getKey());
        assertEquals(GenerateThreeDRequest.class, handler.getSubmitParamsType());
        handler.validateSubmitParams(request);
        TaskSubmitResult submitted = handler.submit(request, null);
        assertSame(request, model.request);
        assertNull(model.queriedId);
        assertEquals(AsyncTaskStatus.RUNNING, submitted.getStatus());
        assertNull(submitted.getResult());
        TaskQueryResult queried = handler.query(submitted.getQueryParams(), null);
        assertEquals("job", model.queriedId);
        assertSame(model.query, queried.getResult());
        assertEquals("SUCCEEDED", queried.getProviderStatus());
    }

    /** 注册表要求键非空且每个处理器都有可用的模型客户端。 */
    @Test
    public void validatesHandlerAndRequest() {
        assertThrows(IllegalArgumentException.class, () -> new ThreeDAsyncTaskHandler(null, model));
        assertThrows(IllegalArgumentException.class, () -> new ThreeDAsyncTaskHandler("  ", model));
        assertThrows(IllegalArgumentException.class, () -> new ThreeDAsyncTaskHandler("3d", null));
        assertThrows(IllegalArgumentException.class, () -> handler.validateSubmitParams(null));
    }

    /** 允许签名 URL 及多视图空位，拒绝本地地址、内联数据和含账号密码的地址。 */
    @Test
    public void requiresRemoteImagesWithoutEmbeddedContent() {
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        request.setReferenceImage(Image.ofUrl("https://example.com/front.png?key=a%2Fb"));
        request.addReferenceImage(null);
        request.addReferenceImage(Image.ofUrl("http://example.com/back.jpg"));
        handler.validateSubmitParams(request);
        assertNull(request.getReferenceImages().get(0));

        for (String url : new String[]{null, " ", "file:///tmp/a", "data:image/png;base64,AA==",
            "https:/front.png", "https://user:pass@example.com/a", "http://bad host/a"}) {
            request.setReferenceImage(Image.ofUrl(url));
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> handler.validateSubmitParams(request));
            assertTrue(error.getMessage().contains("referenceImage"));
            assertFalse(error.getMessage().contains("pass"));
        }
        request.setReferenceImage(Image.ofBytes(new byte[]{1}, "image/png"));
        assertThrows(IllegalArgumentException.class, () -> handler.validateSubmitParams(request));
        request.setReferenceImage(null);
        request.getReferenceImages().get(1).setB64Json("AA==");
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
            () -> handler.validateSubmitParams(request));
        assertTrue(error.getMessage().contains("referenceImages[1]"));
    }

    /** 同时检查提交和查询的全部状态映射，包括无需远端编号的同步终态。 */
    @Test
    public void mapsAllStates() {
        assertStatus(ThreeDTaskStatus.SUBMITTED, AsyncTaskStatus.SUBMITTED);
        assertStatus(ThreeDTaskStatus.QUEUED, AsyncTaskStatus.RUNNING);
        assertStatus(ThreeDTaskStatus.RUNNING, AsyncTaskStatus.RUNNING);
        assertStatus(ThreeDTaskStatus.UNKNOWN, AsyncTaskStatus.RUNNING);
        assertStatus(ThreeDTaskStatus.SUCCEEDED, AsyncTaskStatus.SUCCEEDED);
        assertStatus(ThreeDTaskStatus.FAILED, AsyncTaskStatus.FAILED);
        assertStatus(ThreeDTaskStatus.CANCELED, AsyncTaskStatus.CANCELED);
        assertStatus(ThreeDTaskStatus.TIMED_OUT, AsyncTaskStatus.TRACKING_TIMED_OUT);
    }

    /** 仅成功结果携带业务响应，查询回执中的请求编号不能替换任务编号。 */
    private void assertStatus(ThreeDTaskStatus status, AsyncTaskStatus expected) {
        model.submission = response(status, status.isTerminal() ? null : "job");
        model.query = response(status, "request-id");
        TaskSubmitResult submitted = handler.submit(new GenerateThreeDRequest(), null);
        assertEquals(expected, submitted.getStatus());
        assertEquals(expected.isQueryable(), submitted.getQueryParams() != null);
        assertSame(status == ThreeDTaskStatus.SUCCEEDED ? model.submission : null, submitted.getResult());

        TaskQueryResult queried = handler.query(new TaskQueryParams("job"), null);
        assertEquals(expected, queried.getStatus());
        assertEquals(status.name(), queried.getProviderStatus());
        assertNull(queried.getNextQueryParams());
        assertSame(status == ThreeDTaskStatus.SUCCEEDED ? model.query : null, queried.getResult());
    }

    /** 明确的生成失败保留服务商错误码和原因，不应再次查询。 */
    @Test
    public void preservesTerminalErrors() {
        model.submission = ThreeDResponse.error("InvalidInput", "invalid");
        model.query = ThreeDResponse.error("Failed", "failed");
        TaskSubmitResult submitted = handler.submit(new GenerateThreeDRequest(), null);
        assertEquals(AsyncTaskStatus.FAILED, submitted.getStatus());
        assertEquals("InvalidInput", submitted.getErrorCode());
        assertEquals("invalid", submitted.getErrorMessage());
        TaskQueryResult queried = handler.query(new TaskQueryParams("job"), null);
        assertEquals(AsyncTaskStatus.FAILED, queried.getStatus());
        assertEquals("Failed", queried.getErrorCode());
        assertEquals("failed", queried.getErrorMessage());
    }

    /** 受理结果不明交给 Worker 防止重提，查询结果不明交给重试策略。 */
    @Test
    public void distinguishesMissingReceiptsAndTransientErrors() {
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        assertThrows(IllegalStateException.class, () -> handler.submit(request, null));
        model.submission = response(ThreeDTaskStatus.SUBMITTED, " ");
        assertThrows(IllegalStateException.class, () -> handler.submit(request, null));
        TaskQueryParams params = new TaskQueryParams("job");
        assertThrows(IllegalStateException.class, () -> handler.query(params, null));
        model.query = ThreeDResponse.error("503", "busy");
        model.query.setStatus(ThreeDTaskStatus.UNKNOWN);
        IllegalStateException error = assertThrows(IllegalStateException.class, () -> handler.query(params, null));
        assertTrue(error.getMessage().contains("503"));
        assertTrue(error.getMessage().contains("busy"));
    }
}
