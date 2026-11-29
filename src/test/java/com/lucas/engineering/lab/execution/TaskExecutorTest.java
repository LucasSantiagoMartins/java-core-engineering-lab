package com.lucas.engineering.lab.execution;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

import com.lucas.engineering.lab.metrics.TaskMetrics;
import com.lucas.engineering.lab.task.Task;
import com.lucas.engineering.lab.task.TaskStatus;

class TaskExecutorTest {
    TaskExecutor executor = new TaskExecutor(new TaskMetrics());

    @Test
    void shouldCompleteTaskSuccessfully() {

        Task emailTask = new Task(
                "Send welcome email",
                "Send Email",
                () -> {
                });

        ExecutionResult emailResult = executor.execute(emailTask);

        assertEquals(emailResult.status(), TaskStatus.COMPLETED);
        assertTrue(emailResult.isSuccessful());
    }

    @Test
    void shouldMarkAsFailedWhenExecutionThrowsException() {

        Task paymentTask = new Task(
                "Process payment",
                "Process customer payment",
                () -> {
                    throw new RuntimeException("Payment gateway unavailable");
                });

        ExecutionResult paymentResult = executor.execute(paymentTask);

        assertEquals(paymentResult.status(), TaskStatus.FAILED);
        assertFalse(paymentResult.isSuccessful());
        assertEquals(paymentResult.failureMessage(), "Payment gateway unavailable");
    }

    @Test
    void shouldNotExecuteCompletedTask() {

        Task reportTask = new Task(
                "Generate report",
                "Generate monthly report",
                () -> {
                });

        executor.execute(reportTask);

        assertThrows(IllegalStateException.class, () -> executor.execute(reportTask));
    }

    @Test
    void shouldUpdateMetricsWhenTaskCompletesSuccessfully() {
        TaskMetrics metrics = new TaskMetrics();
        TaskExecutor executor = new TaskExecutor(metrics);

        Task reportTask = new Task(
                "Generate report",
                "Generate monthly report",
                () -> {
                });

        executor.execute(reportTask);

        assertEquals(1, metrics.getCompletedTasks());
        assertEquals(0, metrics.getFailedTasks());
    }

    @Test
    void shouldUpdateMetricsWhenTaskFails() {
        TaskMetrics metrics = new TaskMetrics();
        TaskExecutor executor = new TaskExecutor(metrics);

        Task reportTask = new Task(
                "Generate report",
                "Generate monthly report",
                () -> {
                    throw new RuntimeException();
                });

        executor.execute(reportTask);

        assertEquals(1, metrics.getFailedTasks());
        assertEquals(0, metrics.getCompletedTasks());
    }

    @Test
    void shouldTrackingRunningTasksDuringExecution() throws Exception {
        TaskMetrics metrics = new TaskMetrics();
        TaskExecutor executor = new TaskExecutor(metrics);

        CountDownLatch startedTasks = new CountDownLatch(1);
        CountDownLatch releaseTasks = new CountDownLatch(1);

        Task reportTask = new Task(
                "Generate report",
                "Generate monthly report",
                () -> {
                    startedTasks.countDown();

                    try {
                        releaseTasks.await();
                    } catch (InterruptedException exception) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException(exception);
                    }
                });

        ExecutorService executorService = Executors.newSingleThreadExecutor();

        try {
            Future<ExecutionResult> future = executorService.submit(() -> executor.execute((reportTask)));

            assertTrue(startedTasks.await(5, TimeUnit.SECONDS));
            assertEquals(1, metrics.getRunningTasks());

            releaseTasks.countDown();

            ExecutionResult result = future.get(5, TimeUnit.SECONDS);

            assertEquals(TaskStatus.COMPLETED, result.status());
            assertEquals(0, metrics.getRunningTasks());
            assertEquals(1, metrics.getCompletedTasks());
        } finally {
            releaseTasks.countDown();
            executorService.shutdownNow();
        }
    }
}
