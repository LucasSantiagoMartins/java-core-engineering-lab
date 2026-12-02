package com.lucas.engineering.lab.execution;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import com.lucas.engineering.lab.metrics.TaskMetrics;
import com.lucas.engineering.lab.task.Task;
import com.lucas.engineering.lab.task.TaskRegistry;
import com.lucas.engineering.lab.task.TaskStatus;

class TaskEngineTest {

    private TaskEngine createEngine() {
        TaskQueue queue = new TaskQueue();
        TaskMetrics metrics = new TaskMetrics();

        TaskExecutor executor = new TaskExecutor(metrics);

        TaskScheduler scheduler = new TaskScheduler(
                new TaskRegistry(),
                queue,
                executor);

        TaskWorkerPool workerPool = new TaskWorkerPool(
                queue,
                executor,
                2);

        return new TaskEngine(scheduler, workerPool);
    }

    @Test
    void shouldStartEngine() throws InterruptedException {
        TaskEngine engine = createEngine();

        engine.start();

        assertEquals(TaskEngineStatus.RUNNING, engine.getStatus());
        assertTrue(engine.shutdown(3, TimeUnit.SECONDS));
    }

    @Test
    void shouldRejectSubmissionBeforeStarting() {
        TaskEngine engine = createEngine();

        Task emailTask = new Task(
                "Send welcome email",
                "Send Email",
                () -> {
                });

        assertFalse(engine.submit(emailTask));
        assertEquals(emailTask.getStatus(), TaskStatus.PENDING);
    }

    @Test
    void shouldExecuteSubmittedTask() throws InterruptedException {

        TaskEngine engine = createEngine();
        engine.start();
        AtomicInteger executionCounter = new AtomicInteger(0);

        Task emailTask = new Task(
                "Send welcome email",
                "Send Email",
                executionCounter::incrementAndGet);

        assertTrue(engine.submit(emailTask));

        engine.shutdown(3, TimeUnit.SECONDS);

        assertEquals(1, executionCounter.get());
        assertEquals(TaskEngineStatus.TERMINATED, engine.getStatus());
        assertEquals(emailTask.getStatus(), TaskStatus.COMPLETED);
    }

    @Test
    void shouldRejectSubmissionAfterShutdown() throws InterruptedException {
        TaskEngine engine = createEngine();

        engine.shutdown(3, TimeUnit.SECONDS);

        AtomicInteger executionCounter = new AtomicInteger(0);

        Task emailTask = new Task(
                "Send welcome email",
                "Send Email",
                executionCounter::incrementAndGet);

        assertFalse(engine.submit(emailTask));

        engine.shutdown(3, TimeUnit.SECONDS);

        assertEquals(0, executionCounter.get());
        assertEquals(emailTask.getStatus(), TaskStatus.PENDING);
    }

    @Test
    void shouldNotAllowStartingEngineTwice() {
        TaskEngine engine = createEngine();

        engine.start();

        assertThrows(
                IllegalStateException.class,
                engine::start);

        assertTrue(assertDoesNotThrow(
                () -> engine.shutdown(3, TimeUnit.SECONDS)));

    }

    @Test
    void shouldTerminateEngineEvenIfNeverStarted() throws InterruptedException {
        TaskEngine engine = createEngine();

        assertTrue(
                engine.shutdown(3, TimeUnit.SECONDS));

        assertEquals(
                TaskEngineStatus.TERMINATED,
                engine.getStatus());
    }
}
