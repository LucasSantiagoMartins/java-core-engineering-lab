package com.lucas.engineering.lab.execution;

import java.util.Objects;
import java.util.concurrent.TimeUnit;

import com.lucas.engineering.lab.task.Task;

public class TaskEgine {
    private final TaskScheduler scheduler;
    private final TaskWorkerPool workerPool;

    private TaskEgineStatus status = TaskEgineStatus.NEW;

    public TaskEgine(TaskScheduler scheduler, TaskWorkerPool workerPool) {
        this.scheduler = scheduler;
        this.workerPool = workerPool;
    }

    public synchronized void start() {
        if (status != TaskEgineStatus.NEW) {
            throw new IllegalStateException("TaskEgine can only be started once.");
        }
        status = TaskEgineStatus.RUNNING;

        workerPool.start();
    }

    public synchronized boolean submit(Task task) {
        Objects.requireNonNull(task, "TaskEgine is not running. Cannot submit tasks.");

        if(status != TaskEgineStatus.RUNNING) {
            return false;
        }

        return scheduler.submit(task);
    }

    public synchronized boolean shutdown(long timeout, TimeUnit unit) throws InterruptedException {

        synchronized (this) {
            if (status == TaskEgineStatus.TERMINATED) {
                return true;
            }

            if (status == TaskEgineStatus.NEW) {
                scheduler.stopAcceptingSubmissions();
                status = TaskEgineStatus.TERMINATED;
                return true;
            }

            status = TaskEgineStatus.SHUTTING_DOWN;
            scheduler.stopAcceptingSubmissions();
        }

        boolean terminated = workerPool.shutdown(timeout, unit);
        
        if (terminated) {
            synchronized (this) {
                status = TaskEgineStatus.TERMINATED;
            }
        }

        return terminated;
    }

    public synchronized TaskEgineStatus getStatus() {
        return status;
    }

}
