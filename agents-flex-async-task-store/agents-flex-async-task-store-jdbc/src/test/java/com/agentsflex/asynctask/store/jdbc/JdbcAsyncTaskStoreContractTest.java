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

import com.agentsflex.core.store.jdbc.JdbcStoreDialect;
import com.agentsflex.asynctask.*;
import com.agentsflex.asynctask.policy.*;
import com.agentsflex.asynctask.store.*;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.Assert.*;

/**
 * JDBC Store 契约测试。
 *
 * <p>默认使用 H2，也可使用独立的外部数据库，重点保障完整快照恢复、乐观锁、调度顺序、
 * 延迟提交、租约 fencing 和并发领取，而不是只验证 SQL 能否执行。</p>
 */
public class JdbcAsyncTaskStoreContractTest {
    @Test
    public void shouldUseDatabaseTimeQuery() {
        assertEquals("SELECT CURRENT_TIMESTAMP FROM DUAL",
            JdbcStoreDialect.from("Oracle").getTimeQuery());
        assertEquals("SELECT CURRENT_TIMESTAMP FROM DUAL",
            JdbcStoreDialect.from("Oracle Database 23ai").getTimeQuery());
        assertEquals("SELECT UNIX_TIMESTAMP(CURRENT_TIMESTAMP(3)) * 1000",
            JdbcStoreDialect.from("MySQL").getTimeQuery());
        assertEquals("SELECT CURRENT_TIMESTAMP",
            JdbcStoreDialect.from("H2").getTimeQuery());
    }

    @Test
    public void shouldChooseColumnTypesFromJdbcProductNames() {
        assertEquals("BIT", JdbcStoreDialect.from("DM DBMS").getFlagType());
        assertEquals("NUMBER(1)", JdbcStoreDialect.from("Oracle").getFlagType());
        assertEquals("BYTEA", JdbcStoreDialect.from("PostgreSQL").getBinaryType());
        assertEquals("LONGBLOB", JdbcStoreDialect.from("MySQL").getBinaryType());
        assertEquals("BLOB", JdbcStoreDialect.from("H2").getBinaryType());
    }

    private JdbcAsyncTaskStore store;
    private JdbcTestDatabase database;

    @Before
    public void setUp() {
        database = new JdbcTestDatabase("jdbc:h2:mem:async_" + System.nanoTime() + ";DB_CLOSE_DELAY=-1");
        database.openStore();
        store = database.openStore();
    }

    @After
    public void tearDown() throws Exception {
        if (database != null) database.close();
    }

    @Test
    public void shouldUseDatabaseClockAndPreserveLongTimestamps() {
        long before = System.currentTimeMillis();
        long now = store.currentTimeMillis();
        assertTrue("Database clock differs by more than 30 seconds: " + now,
            now >= before - 30000 && now <= System.currentTimeMillis() + 30000);
        AsyncTask task = task("clock", AsyncTaskStatus.RUNNING, now, now);
        store.create(task);
        assertTrue(store.claimDueTasks("worker", now - 1, 60000, 1).isEmpty());
        AsyncTask claimed = store.claimDueTasks("worker", now, 60000, 1).get(0);
        assertEquals(now + 60000, store.load(claimed.getId()).getLeaseUntil());
    }

    @Test
    public void shouldRoundTripLargeSnapshotsOnCreateAndUpdate() {
        String text = String.join("", Collections.nCopies(102400, "x"));
        AsyncTask source = task("large", AsyncTaskStatus.SUBMITTED, 10, 100);
        source.setResult(text);
        store.create(source);
        AsyncTask saved = store.load("large");
        assertEquals(text, saved.getResult());
        saved.setResult("更新" + text);
        store.save(saved, saved.getVersion());
        assertEquals("更新" + text, store.load("large").getResult());
    }

    /**
     * 创建后应隔离调用方修改，CAS 保存成功递增版本，旧版本必须失败。
     */
    @Test
    public void shouldPersistDefensiveSnapshotAndEnforceCas() {
        AsyncTask source = task("task", AsyncTaskStatus.SUBMITTED, 10, 100);
        AsyncTask created = store.create(source);
        source.setStatus(AsyncTaskStatus.FAILED);
        assertEquals(AsyncTaskStatus.SUBMITTED, store.load("task").getStatus());
        created.setStatus(AsyncTaskStatus.RUNNING);
        assertEquals(1, store.save(created, 0).getVersion());
        expect(AsyncTaskVersionConflictException.class, () -> store.save(created, 0));
        assertNull(store.load("missing"));
    }

    /**
     * 提交队列先按优先级，再按计划时间领取；未来任务不得提前提交。
     */
    @Test
    public void shouldClaimDueSubmissionsByPriority() {
        store.create(submission("low", 1, 10));
        store.create(submission("future", 100, 1000));
        store.create(submission("high", 9, 20));
        AsyncTaskAdmissionPolicy allow = (candidate, all, now) -> true;
        List<AsyncTask> claimed = store.claimDueSubmissions("worker", 100, 1000, 10, allow);
        assertEquals(2, claimed.size());
        assertEquals("high", claimed.get(0).getId());
        assertEquals("low", claimed.get(1).getId());
        assertEquals(AsyncTaskStatus.SUBMITTING, claimed.get(0).getStatus());
    }

    /**
     * 即使准入策略拒绝供应商，也必须领取已取消或已过期任务，以便 Worker 写入本地终态。
     */
    @Test
    public void shouldClaimCanceledAndExpiredSubmissionsWithoutAdmission() {
        AsyncTask canceled = submission("canceled", 0, 0);
        canceled.setCancellationRequested(true);
        AsyncTask expired = submission("expired", 0, 0);
        expired.setDeadlineAt(50);
        store.create(canceled);
        store.create(expired);

        List<AsyncTask> claimed = store.claimDueSubmissions(
            "worker", 100, 1000, 10, (candidate, all, now) -> false);
        assertEquals(2, claimed.size());
    }

    @Test
    public void shouldKeepAdmissionWindowAndSkipProcessedTasksWhenClaimingOneAtATime() {
        for (int i = 0; i < 10; i++) {
            store.create(submission("s" + i, 0, i));
        }
        AsyncTask claimed = store.claimNextSubmission("worker", 100, 50, 2,
            (candidate, all, now) -> candidate.getScheduledSubmitAt() >= 8, Collections.singleton("s8"));
        assertEquals("s9", claimed.getId());
        assertEquals(150, claimed.getLeaseUntil());
        assertEquals(AsyncTaskStatus.PENDING_SUBMIT, store.load("s0").getStatus());

        store.create(task("q1", AsyncTaskStatus.RUNNING, 1, 0));
        store.create(task("q2", AsyncTaskStatus.RUNNING, 2, 0));
        AsyncTask next = store.claimNextQuery("worker", 120, 50, Collections.singleton("q1"));
        assertEquals("q2", next.getId());
        assertEquals(170, next.getLeaseUntil());
        assertNull(store.load("q1").getLeaseId());
    }

    @Test
    public void shouldClaimCancellationRecordedAfterCreation() {
        store.create(submission("cancel", 0, 0));
        assertTrue(store.requestCancellation("cancel"));
        List<AsyncTask> claimed = store.claimDueSubmissions("worker", 10, 100, 1,
            (candidate, all, now) -> false);
        assertEquals(1, claimed.size());
        assertTrue(claimed.get(0).isCancellationRequested());
    }

    /**
     * 两个线程同时争抢同一到期任务时，数据库条件更新只允许一个 Worker 成功。
     */
    @Test
    public void shouldAllowOnlyOneConcurrentClaim() throws Exception {
        store.create(task("race", AsyncTaskStatus.RUNNING, 0, 100));
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<List<AsyncTask>> a = pool.submit(() -> {
                start.await();
                return store.claimDueTasks("a", 10, 1000, 1);
            });
            Future<List<AsyncTask>> b = pool.submit(() -> {
                start.await();
                return store.claimDueTasks("b", 10, 1000, 1);
            });
            start.countDown();
            assertEquals(1, a.get().size() + b.get().size());
        } finally {
            pool.shutdownNow();
        }
    }

    /** 提交 Worker 崩溃后结果不可判定，必须转为 SUBMIT_UNKNOWN 且不得自动重复提交。 */
    @Test
    public void shouldMarkExpiredSubmittingTaskUnknownWithoutResubmitting() {
        store.create(submission("submit-once", 1, 0));
        assertEquals(1, store.claimDueSubmissions(
            "dead-worker", 10, 20, 1, (candidate, all, now) -> true).size());

        assertTrue(store.requestCancellation("submit-once"));
        assertTrue(store.claimDueSubmissions(
            "new-worker", 30, 20, 1, (candidate, all, now) -> true).isEmpty());
        AsyncTask recovered = store.load("submit-once");
        assertEquals(AsyncTaskStatus.SUBMIT_UNKNOWN, recovered.getStatus());
        assertNull(recovered.getLeaseOwner());
        assertTrue(recovered.isCancellationRequested());
    }

    /**
     * 租约只能由 owner 和 leaseId 同时匹配的 Worker 续期或释放，取消标记保持单调且不能修改终态。
     */
    @Test
    public void shouldFenceLeaseAndKeepCancellationMonotonic() {
        store.create(task("leased", AsyncTaskStatus.RUNNING, 0, 100));
        AsyncTask claimed = store.claimDueTasks("worker", 10, 100, 1).get(0);
        assertEquals(300, store.renewLease("leased", "worker", claimed.getLeaseId(), 20, 300).getLeaseUntil());
        expect(IllegalStateException.class, () -> store.renewLease("leased", "other", claimed.getLeaseId(), 20, 400));
        store.releaseLease("leased", "other", claimed.getLeaseId());
        assertEquals("worker", store.load("leased").getLeaseOwner());
        store.releaseLease("leased", "worker", claimed.getLeaseId());
        assertTrue(store.requestCancellation("leased"));
        assertFalse(store.requestCancellation("leased"));
        assertTrue(store.load("leased").isCancellationRequested());
        AsyncTask staleCancellation = store.load("leased");
        staleCancellation.setCancellationRequested(false);
        assertTrue(store.save(staleCancellation, staleCancellation.getVersion()).isCancellationRequested());
        store.create(task("submit-unknown", AsyncTaskStatus.SUBMIT_UNKNOWN, 0, 100));
        assertFalse(store.requestCancellation("submit-unknown"));
    }

    private AsyncTask submission(String id, int priority, long at) {
        AsyncTask t = task(id, AsyncTaskStatus.PENDING_SUBMIT, 0, 100);
        t.setPriority(priority);
        t.setScheduledSubmitAt(at);
        return t;
    }

    private AsyncTask task(String id, AsyncTaskStatus status, long next, long created) {
        AsyncTask t = new AsyncTask();
        t.setId(id);
        t.setHandlerKey("test");
        t.setStatus(status);
        t.setNextQueryAt(next);
        t.setCreatedAt(created);
        t.setProviderKey("provider");
        return t;
    }

    private void expect(Class<? extends Throwable> type, Runnable call) {
        try {
            call.run();
            fail("应抛出 " + type.getName());
        } catch (Throwable error) {
            if (!type.isInstance(error)) throw error;
        }
    }
}
