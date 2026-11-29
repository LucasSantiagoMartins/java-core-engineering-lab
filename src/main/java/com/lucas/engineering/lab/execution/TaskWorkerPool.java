package com.lucas.engineering.lab.execution;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class TaskWorkerPool {
    private final TaskQueue queue;
    private final TaskExecutor taskExecutor;
    private final int workerCount;
    private volatile boolean running;
    private final List<TaskWorker> workers = new ArrayList<>();

    private ExecutorService executorService;

    public TaskWorkerPool(TaskQueue queue, TaskExecutor taskExecutor, int workerCount) {
        this.queue = Objects.requireNonNull(queue);
        this.taskExecutor = Objects.requireNonNull(taskExecutor);

        if (workerCount <= 0) {

            throw new IllegalArgumentException("Worker count must be greater than zero.");
        }

        this.workerCount = workerCount;
    }

    public synchronized void start() {
        if (executorService != null) {
            throw new IllegalStateException("Worker pool has already been started.");
        }

        executorService = Executors.newFixedThreadPool(workerCount);
        running = true;
        for (int i = 0; i < workerCount; i++) {
            TaskWorker worker = new TaskWorker(queue, taskExecutor);
            workers.add(worker);
            executorService.submit(worker);
        }
    }

    public boolean shutdown(long timeout, TimeUnit unit)
            throws InterruptedException {

        Objects.requireNonNull(unit, "TimeUnit cannot be null");

        shutdown();

        if (awaitTermination(timeout, unit)) {
            return true;
        }

        ExecutorService service = executorService;

        if (service == null) {
            return true;
        }

        service.shutdownNow();
        return awaitTermination(timeout, unit);
    }

    public synchronized void shutdown() {
        if (executorService == null) {
            return;
        }

        running = false;

        for (TaskWorker worker : workers) {
            worker.shutdown();
        }

        executorService.shutdown();
    }

    public synchronized boolean awaitTermination(long timeout, TimeUnit unit) throws InterruptedException {
        ExecutorService service = executorService;

        if (service == null)
            return true;

        return service.awaitTermination(timeout, unit);
    }

    public boolean isRunning() {
        return running;
    }
}
