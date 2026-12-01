package com.lucas.engineering.lab.execution;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

import com.lucas.engineering.lab.metrics.TaskMetrics;
import com.lucas.engineering.lab.task.Task;
import com.lucas.engineering.lab.task.TaskRegistry;
import com.lucas.engineering.lab.task.TaskStatus;

class TaskSchedulerTest {

    TaskRegistry registry = new TaskRegistry();

    TaskQueue queue = new TaskQueue();

    TaskMetrics metrics = new TaskMetrics();

    TaskExecutor executor = new TaskExecutor(metrics);

    private TaskScheduler createScheduler() {
        return new TaskScheduler(registry, queue, executor);
    }

    @Test
    void shouldSubmitTask() {
        TaskScheduler scheduler = createScheduler();

        Task task = new Task(
                "Send Email",
                "Send welcome email",
                () -> {
                });

        assertTrue(scheduler.submit(task));
        assertEquals(1, scheduler.pendingTasksCount());
        assertEquals(1, scheduler.registeredTasksCount());
    }

    @Test
    void shouldExecuteNextTask() {
        TaskScheduler scheduler = createScheduler();

        Task task = new Task(
                "Send Email",
                "Send welcome email",
                () -> {
                });

        scheduler.submit(task);
        Optional<ExecutionResult> result = scheduler.executeNext();

        assertTrue(result.isPresent());
        assertEquals(TaskStatus.COMPLETED, result.orElseThrow().status());
        assertEquals(0, scheduler.pendingTasksCount());
    }

    @Test
    void shouldReturnEmptyWhenThereAreNoPendingTasks() {
        TaskScheduler scheduler = createScheduler();

        Optional<ExecutionResult> result = scheduler.executeNext();

        assertTrue(result.isEmpty());
        assertEquals(0, scheduler.pendingTasksCount());
    }

    @Test
    void shouldAcceptOnlyOnenConcurrentSubmissionOfSameTask() throws Exception {
        TaskScheduler scheduler = createScheduler();

        Task task = new Task(
                "Send Email",
                "Send welcome email",
                () -> {
                });

        int numberOfThreads = 10;

        CountDownLatch ready = new CountDownLatch(numberOfThreads);
        CountDownLatch start = new CountDownLatch(1);

        ExecutorService executor = Executors.newFixedThreadPool(numberOfThreads);
        List<Future<Boolean>> results = new ArrayList<>();
        try {
            for (int i = 0; i < numberOfThreads; i++) {
                Future<Boolean> result = executor.submit(() -> {
                    ready.countDown();
                    start.await();
                    return scheduler.submit(task);
                });

                results.add(result);
            }

            assertTrue(ready.await(3, TimeUnit.SECONDS));
            start.countDown();
            int acceptedSubmissions = 0;

            for (Future<Boolean> result : results) {
                if (result.get(3, TimeUnit.SECONDS)) {
                    acceptedSubmissions++;
                }
            }

            assertEquals(1, acceptedSubmissions);
            assertEquals(1, scheduler.registeredTasksCount());
            assertEquals(1, scheduler.pendingTasksCount());
        } finally {
            start.countDown();
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(3, TimeUnit.SECONDS));
        }

    }

    @Test
    void shouldRejectSubmissionAffterStoping() {
        TaskRegistry registry = new TaskRegistry();
        TaskQueue queue = new TaskQueue();
        TaskExecutor executor = new TaskExecutor(new TaskMetrics());

        TaskScheduler scheduler = new TaskScheduler(registry, queue, executor);

        Task task = new Task(
                "Send Email",
                "Send welcome email",
                () -> {
                });

        scheduler.stopAcceptingSubmissions();

        boolean submitted = scheduler.submit(task);

        assertFalse(submitted);
        assertEquals(0, scheduler.registeredTasksCount());
        assertEquals(0, scheduler.pendingTasksCount());
        assertFalse(scheduler.isAcceptingSubmissions() );
    }
}
