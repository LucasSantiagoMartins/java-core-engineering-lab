package com.lucas.engineering.lab.execution;

import java.util.Objects;
import java.util.concurrent.TimeUnit;

import com.lucas.engineering.lab.task.Task;

public class TaskEngine {
    private final TaskScheduler scheduler;
    private final TaskWorkerPool workerPool;

    private TaskEngineStatus status = TaskEngineStatus.NEW;

    public TaskEngine(TaskScheduler scheduler, TaskWorkerPool workerPool) {
        this.scheduler = scheduler;
        this.workerPool = workerPool;
    }

    public synchronized void start() {
        if (status != TaskEngineStatus.NEW) {
            throw new IllegalStateException("TaskEngine can only be started once.");
        }
        status = TaskEngineStatus.RUNNING;

        workerPool.start();
    }

    public synchronized boolean submit(Task task) {
        Objects.requireNonNull(task, "TaskEngine is not running. Cannot submit tasks.");

        if (status != TaskEngineStatus.RUNNING) {
            return false;
        }

        return scheduler.submit(task);
    }

    public synchronized boolean shutdown(long timeout, TimeUnit unit) throws InterruptedException {

        synchronized (this) {
            if (status == TaskEngineStatus.TERMINATED) {
                return true;
            }

            if (status == TaskEngineStatus.NEW) {
                scheduler.stopAcceptingSubmissions();
                status = TaskEngineStatus.TERMINATED;
                return true;
            }

            status = TaskEngineStatus.SHUTTING_DOWN;
            scheduler.stopAcceptingSubmissions();
        }

        boolean terminated = workerPool.shutdown(timeout, unit);

        if (terminated) {
            synchronized (this) {
                status = TaskEngineStatus.TERMINATED;
            }
        }

        return terminated;
    }

    public synchronized TaskEngineStatus getStatus() {
        return status;
    }

}
