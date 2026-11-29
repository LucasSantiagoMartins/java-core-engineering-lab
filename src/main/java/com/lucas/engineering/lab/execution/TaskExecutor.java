package com.lucas.engineering.lab.execution;

import java.util.Objects;

import com.lucas.engineering.lab.metrics.TaskMetrics;
import com.lucas.engineering.lab.task.Task;

public class TaskExecutor {
    TaskMetrics metrics = new TaskMetrics();

    public TaskExecutor(TaskMetrics metrics) {
        this.metrics = Objects.requireNonNull(metrics);
    }

    public ExecutionResult execute(Task task) {
        Objects.requireNonNull(task, "Task cannot be null");
        task.start();
        metrics.taskStarted();
        try {
            task.execute();
            task.complete();
            metrics.recordCompletedTask();
            return new ExecutionResult(task.getName(), task.getStatus(), null);
        } catch (RuntimeException exception) {
            task.fail();
            metrics.recordFailedTask();
            return new ExecutionResult(task.getName(), task.getStatus(), exception.getMessage());
        } finally {
            metrics.taskFinished();
        }
    }
}
