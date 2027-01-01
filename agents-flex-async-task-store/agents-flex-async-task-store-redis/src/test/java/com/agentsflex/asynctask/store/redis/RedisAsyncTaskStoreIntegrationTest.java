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
package com.agentsflex.asynctask.store.redis;

import com.agentsflex.asynctask.*;
import com.agentsflex.asynctask.policy.*;
import com.agentsflex.asynctask.store.*;
import org.junit.*;
import redis.clients.jedis.params.ScanParams;
import redis.clients.jedis.resps.ScanResult;

import java.util.*;
import java.util.concurrent.*;

import static org.junit.Assert.*;

/**
 * 在真实 Redis 上验证 Lua 脚本原子性和任务快照恢复。
 *
 * <p>本地没有 Redis 时测试会跳过；CI 可以通过 {@code redis.test.uri} 指向测试实例。
 * 每个用例使用随机键前缀并在结束时清理，不会碰触其他应用数据。</p>
 */
public class RedisAsyncTaskStoreIntegrationTest {
    private RedisAsyncTaskStoreConfig config;
    private RedisAsyncTaskStore store;
    private String prefix;

    /**
     * 建立隔离键空间，并在 Redis 不可用时明确跳过集成测试。
     */
    @Before
    public void setUp() {
        prefix = "agents-flex-async-it:" + UUID.randomUUID() + ":";
        config = RedisAsyncTaskStoreConfig.builder(System.getProperty("redis.test.uri", "redis://127.0.0.1:6379")).keyPrefix(prefix).build();
        try {
            config.jedis().ping();
            store = config.store();
        } catch (RuntimeException error) {
            config.close();
            config = null;
            Assume.assumeNoException("Redis is required for async task integration tests", error);
        }
    }

    /**
     * 删除本测试随机前缀下的键，保证测试可重复运行。
     */
    @After
    public void tearDown() {
        if (config == null) return;
        String cursor = "0";
        do {
            ScanResult<String> scan = config.jedis().scan(cursor, new ScanParams().match(prefix + "*").count(100));
            cursor = scan.getCursor();
            if (!scan.getResult().isEmpty()) config.jedis().del(scan.getResult().toArray(new String[0]));
        } while (!"0".equals(cursor));
        config.close();
    }

    /**
     * 验证创建、CAS、查询领取、续租、释放和取消的完整 Redis 生命周期。
     */
    @Test
    public void shouldPersistCompleteLifecycle() {
        AsyncTask t = task("task", AsyncTaskStatus.RUNNING, 0);
        assertEquals(0, store.create(t).getVersion());
        AsyncTask loaded = store.load("task");
        loaded.setProviderStatus("processing");
        assertEquals(1, store.save(loaded, 0).getVersion());
        AsyncTask claimed = store.claimDueTasks("worker", 10, 100, 1).get(0);
        assertEquals("worker", claimed.getLeaseOwner());
        assertEquals(300, store.renewLease("task", "worker", claimed.getLeaseId(), 20, 300).getLeaseUntil());
        store.releaseLease("task", "worker", claimed.getLeaseId());
        assertNull(store.load("task").getLeaseOwner());
        assertTrue(store.requestCancellation("task"));
        assertFalse(store.requestCancellation("task"));
    }

    /**
     * 验证优先级排序和延迟提交，并确保被策略拒绝的任务仍留在待提交索引。
     */
    @Test
    public void shouldScheduleSubmissionByPriorityAndPolicy() {
        AsyncTask low = task("low", AsyncTaskStatus.PENDING_SUBMIT, 0);
        low.setPriority(1);
        AsyncTask high = task("high", AsyncTaskStatus.PENDING_SUBMIT, 0);
        high.setPriority(9);
        AsyncTask future = task("future", AsyncTaskStatus.PENDING_SUBMIT, 1000);
        store.create(low);
        store.create(high);
        store.create(future);
        List<AsyncTask> values = store.claimDueSubmissions("w", 100, 100, 10, (candidate, all, now) -> !"low".equals(candidate.getId()));
        assertEquals(1, values.size());
        assertEquals("high", values.get(0).getId());
        assertEquals(1, store.claimDueSubmissions("w2", 100, 100, 10, (candidate, all, now) -> true).size());
    }

    /**
     * 两个客户端并发执行 Lua 领取脚本时，只能有一个获得同一任务。
     */
    @Test
    public void shouldAllowOnlyOneConcurrentClaim() throws Exception {
        store.create(task("race", AsyncTaskStatus.RUNNING, 0));
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<List<AsyncTask>> a = pool.submit(() -> {
                start.await();
                return store.claimDueTasks("a", 10, 100, 1);
            });
            Future<List<AsyncTask>> b = pool.submit(() -> {
                start.await();
                return store.claimDueTasks("b", 10, 100, 1);
            });
            start.countDown();
            assertEquals(1, a.get().size() + b.get().size());
        } finally {
            pool.shutdownNow();
        }
    }

    /**
     * 暂停或限额不能阻止已取消、已过期任务被领取并完成本地终态转换。
     */
    @Test
    public void shouldClaimCanceledAndExpiredSubmissionsWithoutAdmission() {
        AsyncTask canceled = task("canceled", AsyncTaskStatus.PENDING_SUBMIT, 0);
        canceled.setCancellationRequested(true);
        AsyncTask expired = task("expired", AsyncTaskStatus.PENDING_SUBMIT, 0);
        expired.setDeadlineAt(50);
        store.create(canceled);
        store.create(expired);

        assertEquals(2, store.claimDueSubmissions(
            "worker", 100, 100, 10, (candidate, all, now) -> false).size());
    }

    /**
     * 模拟 Worker 领取后直接崩溃；租约到期后任务必须仍可被其他 Worker 发现并重新领取。
     */
    @Test
    public void shouldRecoverTaskAfterWorkerLeaseExpires() {
        store.create(task("recover", AsyncTaskStatus.RUNNING, 0));
        AsyncTask first = store.claimDueTasks("dead-worker", 10, 20, 1).get(0);
        assertTrue(store.claimDueTasks("early", 29, 20, 1).isEmpty());
        AsyncTask recovered = store.claimDueTasks("new-worker", 30, 20, 1).get(0);
        assertNotEquals(first.getLeaseId(), recovered.getLeaseId());
        assertEquals("new-worker", recovered.getLeaseOwner());
    }

    /**
     * 提交请求的结果在 Worker 崩溃后不可判定，不能自动重提并在供应商侧创建重复任务。
     */
    @Test
    public void shouldNotResubmitAfterSubmittingLeaseExpires() {
        store.create(task("submit-once", AsyncTaskStatus.PENDING_SUBMIT, 0));
        assertEquals(1, store.claimDueSubmissions(
            "dead-worker", 10, 20, 1, (candidate, all, now) -> true).size());

        assertTrue(store.claimDueSubmissions(
            "new-worker", 30, 20, 1, (candidate, all, now) -> true).isEmpty());
        assertEquals(AsyncTaskStatus.SUBMIT_UNKNOWN, store.load("submit-once").getStatus());
        assertNull(store.load("submit-once").getLeaseOwner());
    }

    /** Redis 实现必须与 Store SPI 保持重复创建、CAS、租约 fencing 和终态取消契约一致。 */
    @Test
    public void shouldEnforceCasLeaseAndCancellationBoundaries() {
        AsyncTask created = store.create(task("boundaries", AsyncTaskStatus.RUNNING, 0));
        expect(IllegalStateException.class,
            () -> store.create(task("boundaries", AsyncTaskStatus.RUNNING, 0)));

        AsyncTask update = created.copy();
        update.setProviderStatus("first");
        assertEquals(1, store.save(update, 0).getVersion());
        expect(AsyncTaskVersionConflictException.class, () -> store.save(update, 0));

        AsyncTask claimed = store.claimDueTasks("owner", 10, 100, 1).get(0);
        expect(IllegalStateException.class,
            () -> store.renewLease("boundaries", "other", claimed.getLeaseId(), 20, 200));
        store.releaseLease("boundaries", "other", claimed.getLeaseId());
        assertEquals("owner", store.load("boundaries").getLeaseOwner());

        AsyncTask done = task("done", AsyncTaskStatus.SUCCEEDED, 0);
        store.create(done);
        assertFalse(store.requestCancellation("done"));
        assertFalse(store.requestCancellation("missing"));
    }

    @Test
    public void shouldKeepAdmissionWindowAndSkipProcessedTasksWhenClaimingOneAtATime() {
        for (int i = 0; i < 10; i++) {
            store.create(task("s" + i, AsyncTaskStatus.PENDING_SUBMIT, i));
        }
        AsyncTask claimed = store.claimNextSubmission("worker", 100, 50, 2,
            (candidate, all, now) -> candidate.getScheduledSubmitAt() >= 8, Collections.singleton("s8"));
        assertEquals("s9", claimed.getId());
        assertEquals(150, claimed.getLeaseUntil());
        assertEquals(AsyncTaskStatus.PENDING_SUBMIT, store.load("s0").getStatus());

        store.create(task("q1", AsyncTaskStatus.RUNNING, 1));
        store.create(task("q2", AsyncTaskStatus.RUNNING, 2));
        AsyncTask next = store.claimNextQuery("worker", 120, 50, Collections.singleton("q1"));
        assertEquals("q2", next.getId());
        assertEquals(170, next.getLeaseUntil());
        assertNull(store.load("q1").getLeaseId());
    }

    /** 无效领取参数应在访问 Redis 前失败。 */
    @Test
    public void shouldValidateClaimArguments() {
        expect(IllegalArgumentException.class, () -> store.claimDueTasks(null, 0, 1, 1));
        expect(IllegalArgumentException.class, () -> store.claimDueTasks("worker", 0, 0, 1));
        expect(IllegalArgumentException.class, () -> store.claimDueTasks("worker", 0, 1, 0));
        expect(IllegalArgumentException.class,
            () -> store.claimDueSubmissions("worker", 0, 1, 1, null));
    }

    private void expect(Class<? extends Throwable> type, Runnable call) {
        try {
            call.run();
            fail("Expected " + type.getName());
        } catch (Throwable error) {
            if (!type.isInstance(error)) throw error;
        }
    }

    private AsyncTask task(String id, AsyncTaskStatus status, long due) {
        AsyncTask t = new AsyncTask();
        t.setId(id);
        t.setHandlerKey("test");
        t.setProviderKey("provider");
        t.setStatus(status);
        t.setCreatedAt(1);
        t.setScheduledSubmitAt(due);
        t.setNextQueryAt(due);
        return t;
    }
}
