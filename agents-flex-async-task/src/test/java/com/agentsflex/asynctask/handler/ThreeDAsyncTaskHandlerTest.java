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
import com.agentsflex.asynctask.TaskQueryResult;
import com.agentsflex.asynctask.TaskSubmitResult;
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
}
