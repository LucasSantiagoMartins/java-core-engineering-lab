package com.lucas.engineering.lab.metrics;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.Test;

public class TaskMetricsTest {
    @Test
    void shouldRecordCompletedTaskConcurrently() throws Exception {
        TaskMetrics metrics = new TaskMetrics();

        int threadCount = 10;
        int incrementsPerThread = 1000;

        ExecutorService executor = Executors.newFixedThreadPool(incrementsPerThread);

        try {
            List<Future<?>> futures = new ArrayList<>();

            for (int i = 0; i < threadCount; i++) {
                Future<?> future = executor.submit(() -> {
                    for (int j = 0; j < incrementsPerThread; j++) {
                        metrics.recordCompletedTask();
                    }
                });

                futures.add(future);
            }

            for (Future<?> future : futures) {
                future.get();
            }

            assertEquals(10_000, metrics.getCompletedTasks());
            assertEquals(0, metrics.getFailedTasks());
            assertEquals(10_000, metrics.getTotalExecutedTasks());

        } finally {
            executor.shutdownNow();
        }
    }
}
