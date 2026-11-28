package com.lucas.engineering.lab.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

class TaskTest {
    @Test
    void shoudStartWithPendingStatus() {

        Task emailTask = new Task(
                "Send welcome email",
                "Send Email",
                () -> System.out.println("Sending email..."));

        TaskStatus status = emailTask.getStatus();

        assertEquals(status, TaskStatus.PENDING);
    }

    @Test
    void shouldAllowOnlyOneThreadToStartTask() throws Exception {
        Task task = new Task(
                "Send Email",
                "Send welcome email",
                () -> {
                });

        int threadCount = 2;

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);

        CountDownLatch ready = new CountDownLatch(threadCount);
        CountDownLatch start = new CountDownLatch(1);

        AtomicInteger successfulStarts = new AtomicInteger();
        AtomicInteger failedStarts = new AtomicInteger();

        try {
            List<Future<?>> futures = new ArrayList<>();

            for (int i = 0; i < threadCount; i++) {
                Future<?> future = executor.submit(() -> {
                    ready.countDown();

                    try {
                        start.await();

                        task.start();
                        successfulStarts.incrementAndGet();

                    } catch (IllegalStateException exception) {
                        failedStarts.incrementAndGet();

                    } catch (InterruptedException exception) {
                        Thread.currentThread().interrupt();
                    }
                });

                futures.add(future);
            }

            assertTrue(ready.await(5, TimeUnit.SECONDS));

            start.countDown();

            for (Future<?> future : futures) {
                future.get(5, TimeUnit.SECONDS);
            }

            assertEquals(1, successfulStarts.get());
            assertEquals(1, failedStarts.get());
            assertEquals(TaskStatus.RUNNING, task.getStatus());

        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }
}
