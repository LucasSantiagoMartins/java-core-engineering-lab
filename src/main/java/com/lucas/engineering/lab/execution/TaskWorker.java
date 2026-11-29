package com.lucas.engineering.lab.execution;

import java.util.Objects;
import java.util.concurrent.TimeUnit;

import com.lucas.engineering.lab.task.Task;

public class TaskWorker implements Runnable {
    private final TaskQueue queue;
    private final TaskExecutor executor;

    private volatile boolean running = true;

    public TaskWorker(TaskQueue queue, TaskExecutor executor) {
        this.queue = Objects.requireNonNull(queue);
        this.executor = Objects.requireNonNull(executor);
    }

    public void shutdown() {
        running = false;
    }

    @Override
    public void run() {

        while (running || !queue.isEmpty()) {
            try {
                Task task = queue.poll(500, TimeUnit.MILLISECONDS);

                if (task != null) {
                    executor.execute(task);
                }

            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }
}
