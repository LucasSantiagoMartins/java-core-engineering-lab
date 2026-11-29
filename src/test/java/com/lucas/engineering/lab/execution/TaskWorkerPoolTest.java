
package com.lucas.engineering.lab.execution;

import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import com.lucas.engineering.lab.metrics.TaskMetrics;
import com.lucas.engineering.lab.task.Task;

import static org.junit.jupiter.api.Assertions.*;

class TaskWorkerPoolTest {

    @Test
    void shouldExecuteTasksConcurrently() throws Exception {

        TaskQueue queue = new TaskQueue();

        TaskExecutor taskExecutor = new TaskExecutor(new TaskMetrics());

        int workerCount = 3;

        CountDownLatch startedTasks = new CountDownLatch(workerCount);

        CountDownLatch releaseTasks = new CountDownLatch(1);

        for (int i = 0; i < workerCount; i++) {

            Task task = new Task(
                    "Task " + i,
                    "Concurrent task",
                    () -> {
                        startedTasks.countDown();

                        try {
                            releaseTasks.await();
                        } catch (InterruptedException exception) {
                            Thread.currentThread().interrupt();
                            throw new RuntimeException(exception);
                        }
                    });

            queue.submit(task);
        }

        TaskWorkerPool pool = new TaskWorkerPool(
                queue,
                taskExecutor,
                workerCount);

        try {
            pool.start();

            boolean allStarted = startedTasks.await(
                    3,
                    TimeUnit.SECONDS);

            assertTrue(
                    allStarted,
                    "All tasks should start concurrently.");

        } finally {
            releaseTasks.countDown();
            pool.shutdown();

            assertTrue(
                    pool.awaitTermination(3, TimeUnit.SECONDS));
        }
    }

    @Test
    void shouldRejectZeroWorkers() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new TaskWorkerPool(
                        new TaskQueue(),
                        new TaskExecutor(new TaskMetrics()),
                        0));
    }

    @Test
    void shouldRejectNegativeWorkerCount() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new TaskWorkerPool(
                        new TaskQueue(),
                        new TaskExecutor(new TaskMetrics()),
                        -1));
    }

    @Test
    void shouldRejectStartingPoolTwice() {
        TaskWorkerPool pool = new TaskWorkerPool(
                new TaskQueue(),
                new TaskExecutor(new TaskMetrics()),
                2);

        try {
            pool.start();

            assertThrows(
                    IllegalStateException.class,
                    pool::start);

        } finally {
            pool.shutdown();
        }
    }

    @Test
    void shouldExposeRunningStateOfWorkerPool() {
        TaskWorkerPool pool = new TaskWorkerPool(
                new TaskQueue(),
                new TaskExecutor(new TaskMetrics()),
                2);

        assertFalse(pool.isRunning());
        pool.start();
        assertTrue(pool.isRunning());
        pool.shutdown();
        assertFalse(pool.isRunning());
    }

    @Test
    void shouldCompletePendingTasksBeforeShutdown() throws Exception {
        TaskQueue queue = new TaskQueue();
        TaskMetrics metrics = new TaskMetrics();

        TaskExecutor taskExecutor = new TaskExecutor(metrics);

        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);

        Task task = new Task(
                "Generate Report",
                "Generate monthly report",
                () -> {
                    started.countDown();

                    try {
                        release.await();
                    } catch (InterruptedException exception) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException(exception);
                    }
                });

        queue.submit(task);

        TaskWorkerPool pool = new TaskWorkerPool(
                queue,
                taskExecutor,
                1);

        pool.start();

        try {
            assertTrue(started.await(5, TimeUnit.SECONDS));

            pool.shutdown();

            assertFalse(pool.awaitTermination(
                    100,
                    TimeUnit.MILLISECONDS));

            release.countDown();

            assertTrue(pool.awaitTermination(
                    5,
                    TimeUnit.SECONDS));

            assertEquals(1, metrics.getCompletedTasks());
            assertEquals(0, metrics.getRunningTasks());

        } finally {
            release.countDown();
            pool.shutdown();
        }
    }

    @Test
    void shouldForceShutdownWhenGracefulShutdownTimesOut()
            throws Exception {

        TaskQueue queue = new TaskQueue();
        TaskMetrics metrics = new TaskMetrics();

        TaskExecutor taskExecutor = new TaskExecutor(metrics);

        CountDownLatch started = new CountDownLatch(1);

        Task task = new Task(
                "Long Running Task",
                "Simulate a task that responds to interruption",
                () -> {
                    started.countDown();

                    try {
                        new CountDownLatch(1).await();
                    } catch (InterruptedException exception) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException(exception);
                    }
                });

        queue.submit(task);

        TaskWorkerPool pool = new TaskWorkerPool(
                queue,
                taskExecutor,
                1);

        pool.start();

        assertTrue(started.await(5, TimeUnit.SECONDS));

        boolean terminated = pool.shutdown(
                500,
                TimeUnit.MILLISECONDS);

        assertTrue(terminated);
        assertEquals(1, metrics.getFailedTasks());
        assertEquals(0, metrics.getRunningTasks());
    }
}
