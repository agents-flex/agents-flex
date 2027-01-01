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
import com.agentsflex.asynctask.support.AsyncTaskTestSupport;

import com.agentsflex.asynctask.handler.*;
import com.agentsflex.asynctask.policy.*;
import com.agentsflex.asynctask.store.*;


import org.junit.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.*;

/** 验证查询轮询、退避重试、终态、超时、取消和租约冲突下的 Worker 行为。 */
public class AsyncTaskWorkerTest {
    @Test
    public void shouldPassQueryParamsAndContextAndPersistSuccess() {
        InMemoryAsyncTaskStore store = new InMemoryAsyncTaskStore();
        AtomicReference<TaskQueryContext> context = new AtomicReference<>();
        AtomicReference<TaskQueryParams> params = new AtomicReference<>();
        AsyncTask task = createTask(store, 60_000);
        task.setQueryCount(4);
        task.setConsecutiveErrors(2);
        task.getQueryParams().putProviderParam("type", "batch");
        task = store.save(task, task.getVersion());

        AsyncTaskHandler<String> handler = handler((p, c) -> {
            params.set(p);
            context.set(c);
            TaskQueryResult result = new TaskQueryResult();
            result.setStatus(AsyncTaskStatus.SUCCEEDED);
            result.setProviderStatus("DONE");
            result.setResult("result");
            return result;
        });
        worker(store, handler, policy(100, 3)).queryDueTasks(1);

        AsyncTask saved = store.load(task.getId());
        assertEquals("batch", params.get().getProviderParams().get("type"));
        assertEquals(task.getId(), context.get().getTaskId());
        assertEquals(4, context.get().getQueryCount());
        assertEquals(2, context.get().getConsecutiveErrors());
        assertEquals(AsyncTaskStatus.SUCCEEDED, saved.getStatus());
        assertEquals("DONE", saved.getProviderStatus());
        assertEquals("result", saved.getResult());
        assertEquals(5, saved.getQueryCount());
        assertEquals(0, saved.getConsecutiveErrors());
        assertNull(saved.getLeaseOwner());
    }

    @Test
    public void shouldScheduleRunningResultAndReplaceQueryParams() {
        InMemoryAsyncTaskStore store = new InMemoryAsyncTaskStore();
        AsyncTask task = createTask(store, 60_000);
        AsyncTaskHandler<String> handler = handler((p, c) -> {
            TaskQueryResult result = new TaskQueryResult();
            result.setStatus(AsyncTaskStatus.RUNNING);
            result.setNextQueryParams(new TaskQueryParams("next-id"));
            return result;
        });
        worker(store, handler, policy(10_000, 3)).queryDueTasks(1);
        AsyncTask saved = store.load(task.getId());
        assertEquals(AsyncTaskStatus.RUNNING, saved.getStatus());
        assertEquals("next-id", saved.getQueryParams().getExternalTaskId());
        assertTrue(saved.getNextQueryAt() > task.getNextQueryAt());
        assertTrue(saved.getNextQueryAt() <= saved.getDeadlineAt());
        assertEquals(0, worker(store, handler, policy(1, 3)).queryDueTasks(1));
    }

    @Test
    public void shouldRetryQueryExceptionsThenFail() {
        InMemoryAsyncTaskStore store = new InMemoryAsyncTaskStore();
        AsyncTask task = createTask(store, 60_000);
        AsyncTaskHandler<String> handler = handler((p, c) -> { throw new IllegalStateException("temporary"); });
        AsyncTaskWorker worker = worker(store, handler, policy(1, 1));
        worker.queryDueTasks(1);
        AsyncTask retried = store.load(task.getId());
        assertEquals(AsyncTaskStatus.SUBMITTED, retried.getStatus());
        assertEquals(1, retried.getConsecutiveErrors());
        assertEquals("temporary", retried.getErrorMessage());

        retried.setNextQueryAt(0);
        store.save(retried, retried.getVersion());
        worker.queryDueTasks(1);
        AsyncTask failed = store.load(task.getId());
        assertEquals(AsyncTaskStatus.FAILED, failed.getStatus());
        assertEquals(2, failed.getConsecutiveErrors());
    }

    @Test
    public void shouldTreatInvalidHandlerResultsAsRetryableErrors() {
        QueryOperation[] invalid = new QueryOperation[] {
            (p, c) -> null,
            (p, c) -> new TaskQueryResult(),
            (p, c) -> result(AsyncTaskStatus.SUBMITTING)
        };
        for (QueryOperation operation : invalid) {
            InMemoryAsyncTaskStore store = new InMemoryAsyncTaskStore();
            AsyncTask task = createTask(store, 60_000);
            worker(store, handler(operation), policy(1, 0)).queryDueTasks(1);
            assertEquals(AsyncTaskStatus.FAILED, store.load(task.getId()).getStatus());
        }
    }

    @Test
    public void shouldTimeoutWithoutCallingProvider() throws Exception {
        InMemoryAsyncTaskStore store = new InMemoryAsyncTaskStore();
        AtomicInteger calls = new AtomicInteger();
        AsyncTask task = createTask(store, 1);
        Thread.sleep(5);
        worker(store, handler((p, c) -> { calls.incrementAndGet(); return result(AsyncTaskStatus.RUNNING); }),
            policy(1, 1)).queryDueTasks(1);
        assertEquals(AsyncTaskStatus.TRACKING_TIMED_OUT, store.load(task.getId()).getStatus());
        assertEquals(0, calls.get());
    }

    @Test
    public void shouldSkipQueryCanceledWhileProcessingEarlierTaskInBatch() {
        InMemoryAsyncTaskStore store = new InMemoryAsyncTaskStore();
        for (int i = 1; i <= 3; i++) {
            store.create(AsyncTaskTestSupport.task("task-" + i, AsyncTaskStatus.SUBMITTED, i, Long.MAX_VALUE));
        }
        List<String> calls = new ArrayList<>();
        AsyncTaskHandler<String> handler = handler((p, c) -> {
            calls.add(c.getTaskId());
            if ("task-1".equals(c.getTaskId())) {
                assertTrue(store.requestCancellation("task-2"));
            }
            return result(AsyncTaskStatus.SUCCEEDED);
        });

        assertEquals(3, worker(store, handler, policy(1, 3)).queryDueTasks(3));
        assertEquals(Arrays.asList("task-1", "task-3"), calls);
        assertEquals(AsyncTaskStatus.SUCCEEDED, store.load("task-1").getStatus());
        AsyncTask canceled = store.load("task-2");
        assertEquals(AsyncTaskStatus.CANCELED, canceled.getStatus());
        assertEquals(0, canceled.getQueryCount());
        assertNull(canceled.getLeaseId());
        assertEquals(AsyncTaskStatus.SUCCEEDED, store.load("task-3").getStatus());
    }

    @Test
    public void shouldLeaveNextTaskAvailableToAnotherWorkerDuringQuery() {
        InMemoryAsyncTaskStore store = new InMemoryAsyncTaskStore();
        store.create(AsyncTaskTestSupport.task("first", AsyncTaskStatus.SUBMITTED, 1, Long.MAX_VALUE));
        store.create(AsyncTaskTestSupport.task("second", AsyncTaskStatus.SUBMITTED, 2, Long.MAX_VALUE));
        AtomicReference<String> newLease = new AtomicReference<>();
        AtomicInteger calls = new AtomicInteger();
        AsyncTaskHandler<String> handler = handler((p, c) -> {
            if (calls.incrementAndGet() == 1) {
                assertNull(store.load("second").getLeaseId());
                newLease.set(store.claimDueTasks("other", store.currentTimeMillis(), 10_000, 1).get(0).getLeaseId());
            }
            return result(AsyncTaskStatus.SUCCEEDED);
        });

        assertEquals(1, worker(store, handler, policy(1, 3)).queryDueTasks(2));
        assertEquals(1, calls.get());
        assertEquals(AsyncTaskStatus.SUCCEEDED, store.load("first").getStatus());
        assertNotNull(newLease.get());
        assertEquals(newLease.get(), store.load("second").getLeaseId());
        assertEquals(AsyncTaskStatus.SUBMITTED, store.load("second").getStatus());
    }

    @Test
    public void shouldNotQueryOrReleaseReplacementLeaseBetweenClaimAndDispatch() {
        InMemoryAsyncTaskStore store = new InMemoryAsyncTaskStore();
        store.create(AsyncTaskTestSupport.task("task", AsyncTaskStatus.SUBMITTED, 0, Long.MAX_VALUE));
        AtomicReference<String> replacement = new AtomicReference<>();
        AsyncTaskStore racing = (AsyncTaskStore) Proxy.newProxyInstance(getClass().getClassLoader(),
            new Class<?>[]{AsyncTaskStore.class}, (proxy, method, args) -> {
                Object result = method.invoke(store, args);
                if ("claimNextQuery".equals(method.getName()) && result != null) {
                    store.releaseLease("task", "worker", ((AsyncTask) result).getLeaseId());
                    replacement.set(store.claimDueTasks("worker", store.currentTimeMillis(), 10_000, 1)
                        .get(0).getLeaseId());
                }
                return result;
            });
        AsyncTaskHandler<String> handler = handler((p, c) -> {
            throw new AssertionError("Lost lease must not dispatch a query");
        });
        assertEquals(1, worker(racing, handler, policy(1, 3)).queryDueTasks(1));
        assertNotNull(replacement.get());
        assertEquals(replacement.get(), store.load("task").getLeaseId());
    }

    @Test
    public void shouldQueryEachTaskOnlyOnceEvenWhenItIsDueAgain() {
        InMemoryAsyncTaskStore store = new InMemoryAsyncTaskStore();
        store.create(AsyncTaskTestSupport.task("first", AsyncTaskStatus.RUNNING, 1, Long.MAX_VALUE));
        store.create(AsyncTaskTestSupport.task("second", AsyncTaskStatus.RUNNING, 2, Long.MAX_VALUE));
        List<String> calls = new ArrayList<>();
        AsyncTaskHandler<String> handler = handler((p, c) -> {
            calls.add(c.getTaskId());
            if ("second".equals(c.getTaskId())) {
                AsyncTask first = store.load("first");
                first.setNextQueryAt(0);
                store.save(first, first.getVersion());
            }
            return result(AsyncTaskStatus.RUNNING);
        });
        assertEquals(2, worker(store, handler, policy(1, 3)).queryDueTasks(5));
        assertEquals(Arrays.asList("first", "second"), calls);
        assertEquals(3, store.load("first").getVersion());
    }

    @Test
    public void shouldHonorCancellationRequestedDuringProviderQuery() {
        InMemoryAsyncTaskStore store = new InMemoryAsyncTaskStore();
        AsyncTask task = createTask(store, 60_000);
        AsyncTaskHandler<String> handler = handler((p, c) -> {
            assertTrue(store.requestCancellation(c.getTaskId()));
            return result(AsyncTaskStatus.RUNNING);
        });
        worker(store, handler, policy(1, 3)).queryDueTasks(1);
        AsyncTask saved = store.load(task.getId());
        assertTrue(saved.isCancellationRequested());
        assertEquals(AsyncTaskStatus.CANCELED, saved.getStatus());
    }

    @Test
    public void shouldStartOnlyOneSchedulerAndCloseIt() throws Exception {
        InMemoryAsyncTaskStore store = new InMemoryAsyncTaskStore();
        createTask(store, 60_000);
        CountDownLatch queried = new CountDownLatch(1);
        AsyncTaskWorker worker = worker(store, handler((p, c) -> {
            queried.countDown();
            return result(AsyncTaskStatus.SUCCEEDED);
        }), policy(1, 1));
        worker.start(1, 1);
        worker.start(1, 1);
        assertTrue(worker.isRunning());
        assertTrue(queried.await(2, TimeUnit.SECONDS));
        worker.close();
        assertFalse(worker.isRunning());
        expect(IllegalStateException.class, () -> worker.queryDueTasks(1));
        expect(IllegalStateException.class, () -> worker.start(1, 1));
    }

    @Test
    public void shouldValidateWorkerArguments() {
        InMemoryAsyncTaskStore store = new InMemoryAsyncTaskStore();
        InMemoryAsyncTaskHandlerRegistry registry = new InMemoryAsyncTaskHandlerRegistry();
        AsyncTaskRetryPolicy policy = policy(1, 1);
        expect(IllegalArgumentException.class, () -> new AsyncTaskWorker(null, store, registry, policy, 1));
        expect(IllegalArgumentException.class, () -> new AsyncTaskWorker("w", null, registry, policy, 1));
        expect(IllegalArgumentException.class, () -> new AsyncTaskWorker("w", store, registry, policy, 0));
        AsyncTaskWorker worker = new AsyncTaskWorker("w", store, registry, policy, 1);
        expect(IllegalArgumentException.class, () -> worker.queryDueTasks(0));
        expect(IllegalArgumentException.class, () -> worker.start(0, 1));
        worker.close();
    }

    private AsyncTask createTask(InMemoryAsyncTaskStore store, long timeoutMillis) {
        long now = store.currentTimeMillis();
        return store.create(AsyncTaskTestSupport.task("task-" + now, AsyncTaskStatus.SUBMITTED,
            now, now + timeoutMillis));
    }

    private AsyncTaskWorker worker(AsyncTaskStore store, AsyncTaskHandler<String> handler,
                                   AsyncTaskRetryPolicy policy) {
        return new AsyncTaskWorker("worker", store,
            new InMemoryAsyncTaskHandlerRegistry().register(handler), policy, 10_000);
    }

    private AsyncTaskRetryPolicy policy(long delay, int maxErrors) {
        return new ExponentialAsyncTaskRetryPolicy(delay, delay, Math.max(delay, 10), maxErrors);
    }

    private AsyncTaskHandler<String> handler(QueryOperation operation) {
        return new AsyncTaskHandler<String>() {
            @Override public String getKey() { return "test"; }
            @Override public Class<String> getSubmitParamsType() { return String.class; }
            @Override public TaskSubmitResult submit(String params, TaskSubmitContext context) { throw new UnsupportedOperationException(); }
            @Override public TaskQueryResult query(TaskQueryParams params, TaskQueryContext context) {
                return operation.query(params, context);
            }
        };
    }

    private TaskQueryResult result(AsyncTaskStatus status) {
        TaskQueryResult result = new TaskQueryResult();
        result.setStatus(status);
        return result;
    }

    private void expect(Class<? extends Throwable> type, Runnable runnable) {
        try { runnable.run(); fail("Expected " + type.getName()); }
        catch (Throwable error) { if (!type.isInstance(error)) throw error; }
    }

    private interface QueryOperation {
        TaskQueryResult query(TaskQueryParams params, TaskQueryContext context);
    }
}
