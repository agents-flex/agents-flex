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
package com.agentsflex.asynctask.store.jdbc;

import com.agentsflex.asynctask.AsyncTask;
import com.agentsflex.asynctask.AsyncTaskManager;
import com.agentsflex.asynctask.AsyncTaskStatus;
import com.agentsflex.asynctask.AsyncTaskWorker;
import com.agentsflex.asynctask.handler.InMemoryAsyncTaskHandlerRegistry;
import com.agentsflex.asynctask.handler.ThreeDAsyncTaskHandler;
import com.agentsflex.asynctask.policy.ExponentialAsyncTaskRetryPolicy;
import com.agentsflex.core.model.image.Image;
import com.agentsflex.core.model.threed.GenerateThreeDRequest;
import com.agentsflex.core.model.threed.ThreeDAsset;
import com.agentsflex.core.model.threed.ThreeDGenerationMode;
import com.agentsflex.core.model.threed.ThreeDModel;
import com.agentsflex.core.model.threed.ThreeDResponse;
import com.agentsflex.core.model.threed.ThreeDTaskStatus;
import com.alibaba.fastjson2.JSON;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

/** 通过独立的文件数据库验证 3D 任务在入队、受理和完成之后的持久化恢复。 */
public class ThreeDAsyncTaskRecoveryTest {
    /** 每个测试拥有独立的 H2 文件，测试结束时自动删除。 */
    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    /** 每次重新连接同一个文件，使用默认 JSONB 序列化器，不依赖之前的内存对象。 */
    private JdbcAsyncTaskStore openStore() {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:file:" + folder.getRoot().getAbsolutePath() + "/tasks");
        JdbcAsyncTaskStoreConfig config = JdbcAsyncTaskStoreConfig.builder(dataSource).build();
        config.schema().createIfNotExists();
        return config.store();
    }

    /** 模拟两个独立进程，查询进程不允许再次执行计费提交。 */
    private static class Provider implements ThreeDModel {
        /** 区分当前客户端负责提交还是重启后查询。 */
        private final boolean submitting;

        /** 指定当前 Worker 允许执行的调用。 */
        private Provider(boolean submitting) {
            this.submitting = submitting;
        }

        /** 核对还原后的多视图占位、参数类型和目标格式。 */
        @Override
        public ThreeDResponse generate(GenerateThreeDRequest request) {
            assertTrue(submitting);
            assertEquals(ThreeDGenerationMode.MULTIVIEW_TO_3D, request.getGenerationMode());
            assertEquals("https://example.org/front.png", request.getReferenceImage().getUrl());
            assertNull(request.getReferenceImages().get(0));
            assertEquals("https://example.org/back.png", request.getReferenceImages().get(1).getUrl());
            assertEquals("glb", request.getTargetFormats().get(0));
            assertEquals(42, request.getOption("seed"));
            ThreeDResponse response = new ThreeDResponse();
            response.setTaskId("external-id");
            response.setStatus(ThreeDTaskStatus.QUEUED);
            return response;
        }

        /** 模拟包含预览、多个模型文件及真实适配器所用 JSON 元数据的成功响应。 */
        @Override
        public ThreeDResponse getResult(String taskId) {
            assertFalse(submitting);
            assertEquals("external-id", taskId);
            ThreeDResponse result = new ThreeDResponse();
            result.setTaskId(taskId);
            result.setStatus(ThreeDTaskStatus.SUCCEEDED);
            result.setProgress(100);
            ThreeDAsset glb = ThreeDAsset.ofUrl("https://example.org/model.glb", "glb");
            glb.setThumbnailUrl("https://example.org/thumbnail.jpg");
            glb.setMimeType("model/gltf-binary");
            result.addAsset(glb);
            result.addAsset(ThreeDAsset.ofUrl("https://example.org/model.obj", "obj"));
            result.putMetadata("provider.response", JSON.parseObject("{\"files\":[{\"format\":\"glb\"}]}"));
            return result;
        }
    }

    /** 恢复时只复用注册键，客户端、注册表和 Worker 均重新创建。 */
    private InMemoryAsyncTaskHandlerRegistry registry(boolean submitting) {
        return new InMemoryAsyncTaskHandlerRegistry()
            .register(new ThreeDAsyncTaskHandler("3d:provider", new Provider(submitting)));
    }

    /** 模拟提交前后两次重启，最终从重新打开的数据库读取全部资产和嵌套元数据。 */
    @Test
    public void resumesFromFileWithoutRecreatingRemoteTask() {
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        request.setGenerationMode(ThreeDGenerationMode.MULTIVIEW_TO_3D);
        request.setReferenceImage(Image.ofUrl("https://example.org/front.png"));
        request.addReferenceImage(null);
        request.addReferenceImage(Image.ofUrl("https://example.org/back.png"));
        request.addTargetFormat("glb");
        request.addOption("seed", 42);
        String id = new AsyncTaskManager(openStore(), registry(true)).submit(request, 120000).getId();
        request.setReferenceImage(null);

        ExponentialAsyncTaskRetryPolicy policy = new ExponentialAsyncTaskRetryPolicy(1000, 1000, 2000, 1);
        try (AsyncTaskWorker submitter = new AsyncTaskWorker("submit", openStore(), registry(true), policy, 60000)) {
            assertEquals(1, submitter.submitDueTasks(1));
        }
        JdbcAsyncTaskStore restored = openStore();
        AsyncTask queued = restored.load(id);
        assertNull(queued.getSubmitParams());
        assertEquals("external-id", queued.getQueryParams().getExternalTaskId());
        assertEquals(AsyncTaskStatus.RUNNING, queued.getStatus());
        try (AsyncTaskWorker poller = new AsyncTaskWorker("poll", restored, registry(false), policy, 60000)) {
            assertEquals(0, poller.submitDueTasks(1));
            assertEquals(1, poller.queryDueTasks(1));
        }

        AsyncTask done = openStore().load(id);
        assertEquals(AsyncTaskStatus.SUCCEEDED, done.getStatus());
        ThreeDResponse result = (ThreeDResponse) done.getResult();
        assertEquals("external-id", result.getTaskId());
        assertEquals(Integer.valueOf(100), result.getProgress());
        assertEquals(2, result.getAssets().size());
        assertEquals("https://example.org/thumbnail.jpg", result.getAssets().get(0).getThumbnailUrl());
        assertEquals("model/gltf-binary", result.getAssets().get(0).getMimeType());
        assertEquals("https://example.org/model.obj", result.getAssets().get(1).getUrl());
        Map<?, ?> raw = (Map<?, ?>) result.getMetadata("provider.response");
        List<?> files = (List<?>) raw.get("files");
        assertEquals("glb", ((Map<?, ?>) files.get(0)).get("format"));
    }
}
