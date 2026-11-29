package com.lucas.engineering.lab.metrics;

import java.util.concurrent.atomic.AtomicInteger;

public class TaskMetrics {
    private final AtomicInteger completedTasks = new AtomicInteger(0);
    private final AtomicInteger failedTasks = new AtomicInteger(0);

    public void recordCompletedTask() {
        completedTasks.incrementAndGet();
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
