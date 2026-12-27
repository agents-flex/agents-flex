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
package com.agentsflex.asynctask;

import com.agentsflex.asynctask.handler.InMemoryAsyncTaskHandlerRegistry;
import com.agentsflex.asynctask.handler.ThreeDAsyncTaskHandler;
import com.agentsflex.asynctask.policy.ExponentialAsyncTaskRetryPolicy;
import com.agentsflex.asynctask.store.InMemoryAsyncTaskStore;
import com.agentsflex.core.model.image.Image;
import com.agentsflex.core.model.threed.GenerateThreeDRequest;
import com.agentsflex.core.model.threed.ThreeDAsset;
import com.agentsflex.core.model.threed.ThreeDModel;
import com.agentsflex.core.model.threed.ThreeDResponse;
import com.agentsflex.core.model.threed.ThreeDTaskStatus;
import org.junit.Test;

import static org.junit.Assert.*;

/** 通过真实 Manager、Worker 及内存 Store 验证 3D 任务调度和跨轮次状态。 */
public class ThreeDAsyncTaskRuntimeTest {
    /** 每个测试独占的任务快照和租约。 */
    private final InMemoryAsyncTaskStore store = new InMemoryAsyncTaskStore();
    /** 记录外部调用次数的模拟供应商。 */
    private final Provider provider = new Provider();
    /** 按固定键恢复 3D 请求的注册表。 */
    private final InMemoryAsyncTaskHandlerRegistry registry = new InMemoryAsyncTaskHandlerRegistry()
        .register(new ThreeDAsyncTaskHandler("3d:text", provider));
    /** 测试业务端的提交、读取和取消操作。 */
    private final AsyncTaskManager manager = new AsyncTaskManager(store, registry);
    /** 采用较长间隔，以便验证重试之前不会提前访问供应商。 */
    private final AsyncTaskWorker worker = new AsyncTaskWorker("worker", store, registry,
        new ExponentialAsyncTaskRetryPolicy(60000, 30000, 60000, 2), 60000);

    /** 模拟首次查询失败、排队、完成三个阶段，跟踪重复提交和错误路由。 */
    private static class Provider implements ThreeDModel {
        /** 已提交的计费任务数量。 */
        private int submissions;
        /** 已执行的查询次数，包括失败的尝试。 */
        private int queries;

        /** 模拟远端受理及网络中断造成的回执丢失。 */
        @Override
        public ThreeDResponse generate(GenerateThreeDRequest request) {
            submissions++;
            if ("timeout".equals(request.getPrompt())) throw new IllegalStateException("timeout");
            ThreeDResponse response = new ThreeDResponse();
            response.setTaskId("job-1");
            response.setStatus(ThreeDTaskStatus.SUBMITTED);
            return response;
        }

        /** 第一次返回可重试错误，第二次故意返回单次请求编号，第三次交付模型文件。 */
        @Override
        public ThreeDResponse getResult(String taskId) {
            assertEquals("job-1", taskId);
            queries++;
            if (queries == 1) {
                ThreeDResponse error = ThreeDResponse.error("503", "busy");
                error.setStatus(ThreeDTaskStatus.UNKNOWN);
                return error;
            }
            ThreeDResponse response = new ThreeDResponse();
            if (queries == 2) {
                response.setStatus(ThreeDTaskStatus.QUEUED);
                response.setTaskId("request-2");
            } else {
                response.setStatus(ThreeDTaskStatus.SUCCEEDED);
                response.setTaskId(taskId);
                response.addAsset(ThreeDAsset.ofUrl("https://example.org/result.glb", "glb"));
            }
            return response;
        }
    }

    /** 推进至下一轮到期状态，不通过线程休眠模拟真实时间。 */
    private void makeDue(AsyncTask task) {
        task.setNextQueryAt(store.currentTimeMillis());
        store.save(task, task.getVersion());
    }

    /** 查询异常必须退避，恢复后清除连续错误且始终使用提交时的任务编号。 */
    @Test
    public void retriesQueriesWithoutSubmittingTwice() {
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        request.setPrompt("boat");
        AsyncTask pending = manager.submit(request, 300000);
        assertEquals(AsyncTaskStatus.PENDING_SUBMIT, pending.getStatus());
        assertEquals(0, provider.submissions);
        assertEquals(1, worker.submitDueTasks(1));
        assertNull(manager.get(pending.getId()).getSubmitParams());
        assertEquals(1, worker.queryDueTasks(1));
        AsyncTask retry = manager.get(pending.getId());
        assertEquals(1, retry.getConsecutiveErrors());
        assertTrue(retry.getErrorMessage().contains("503"));
        assertEquals(0, worker.queryDueTasks(1));
        makeDue(retry);
        assertEquals(1, worker.queryDueTasks(1));
        AsyncTask queued = manager.get(pending.getId());
        assertEquals(0, queued.getConsecutiveErrors());
        assertEquals(AsyncTaskStatus.RUNNING, queued.getStatus());
        assertEquals("QUEUED", queued.getProviderStatus());
        assertEquals("job-1", queued.getQueryParams().getExternalTaskId());
        makeDue(queued);
        assertEquals(1, worker.queryDueTasks(1));
        AsyncTask done = manager.get(pending.getId());
        assertEquals(AsyncTaskStatus.SUCCEEDED, done.getStatus());
        assertEquals("glb", ((ThreeDResponse) done.getResult()).getAssets().get(0).getFormat());
        assertEquals(0, worker.queryDueTasks(1));
        assertEquals(1, provider.submissions);
        assertEquals(3, provider.queries);
    }

    /** 拒绝不可持久化的输入，并验证提交超时后不会被再次领取。 */
    @Test
    public void rejectsUnsafeInputsAndStopsOnUnknownSubmission() {
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        request.setReferenceImage(Image.ofUrl("data:image/png;base64,AA=="));
        assertThrows(IllegalArgumentException.class, () -> manager.submit(request, 60000));
        request.setReferenceImage(null);
        request.addOption("file", new byte[]{1});
        assertThrows(IllegalArgumentException.class, () -> manager.submit(request, 60000));
        assertEquals(0, worker.submitDueTasks(10));

        GenerateThreeDRequest timeout = new GenerateThreeDRequest();
        timeout.setPrompt("timeout");
        String id = manager.submit(timeout, 60000).getId();
        assertEquals(1, worker.submitDueTasks(1));
        assertEquals(AsyncTaskStatus.SUBMIT_UNKNOWN, manager.get(id).getStatus());
        assertEquals(0, worker.submitDueTasks(1));
        assertEquals(0, worker.queryDueTasks(1));
        assertEquals(1, provider.submissions);
    }

    /** 按图片输入选择支持的服务商，指定键优先，取消后不再访问远端。 */
    @Test
    public void routesByInputAndRespectsExplicitOverrideAndCancellation() {
        Provider images = new Provider();
        registry.register(new ThreeDAsyncTaskHandler("3d:image", images));
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        request.setReferenceImage(Image.ofUrl("https://example.org/front.jpg"));
        assertThrows(IllegalStateException.class, () -> manager.submit(request, 60000));
        AsyncTaskManager routed = new AsyncTaskManager(store, registry, context -> {
            GenerateThreeDRequest input = (GenerateThreeDRequest) context.getRequest();
            return registry.get(input.getReferenceImage() == null ? "3d:text" : "3d:image");
        });
        AsyncTask selected = routed.submit(request, 60000);
        assertEquals("3d:image", selected.getHandlerKey());
        assertEquals(1, worker.submitDueTasks(1));
        assertEquals(1, images.submissions);
        assertTrue(routed.cancel(selected.getId()));
        worker.queryDueTasks(1);
        assertEquals(AsyncTaskStatus.CANCELED, routed.get(selected.getId()).getStatus());
        assertEquals(0, images.queries);

        AsyncTaskOptions options = new AsyncTaskOptions();
        options.setHandlerKey("3d:text");
        AsyncTask override = routed.submit(request, 60000, options);
        assertEquals("3d:text", override.getHandlerKey());
        assertTrue(routed.cancel(override.getId()));
        worker.submitDueTasks(1);
        assertEquals(0, provider.submissions);
    }
}
