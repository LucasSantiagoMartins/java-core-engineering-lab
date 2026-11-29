package com.lucas.engineering.lab.metrics;

import java.util.concurrent.atomic.AtomicInteger;

public class TaskMetrics {
    private final AtomicInteger completedTasks = new AtomicInteger(0);
    private final AtomicInteger failedTasks = new AtomicInteger(0);
    private final AtomicInteger runningTasks = new AtomicInteger(0);

    public void recordCompletedTask() {
        completedTasks.incrementAndGet();
    }

    public void taskStarted() {
        runningTasks.incrementAndGet();
    }

    public void taskFinished() {
        runningTasks.decrementAndGet();
    }

    public int getRunningTasks() {
        return runningTasks.get();
    }

    public void recordFailedTask() {
        failedTasks.incrementAndGet();
    }

    public int getCompletedTasks() {
        return completedTasks.get();
    }

    public int getFailedTasks() {
        return failedTasks.get();
    }

    public int getTotalExecutedTasks() {
        return failedTasks.get() + completedTasks.get();
    }
}
