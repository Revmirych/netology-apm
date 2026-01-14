package ru.netology.parser.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Сервис для демонстрации использования простых потоков (Thread, Runnable)
 * и примитивов синхронизации
 */
@Service
public class SimpleThreadService {

    private static final Logger log = LoggerFactory.getLogger(SimpleThreadService.class);
    private final AtomicInteger taskCounter = new AtomicInteger(0);

    /**
     * Демонстрация использования простых Thread и Runnable
     */
    public void executeSimpleThread(String taskName) {
        // Создание Runnable задачи
        Runnable task = () -> {
            log.info("Simple thread task '{}' started", taskName);
            try {
                Thread.sleep(100); // Имитация работы
                int count = taskCounter.incrementAndGet();
                log.info("Task '{}' completed. Total tasks: {}", taskName, count);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.error("Task '{}' interrupted", taskName);
            }
        };

        // Создание и запуск потока
        Thread thread = new Thread(task, "simple-thread-" + taskName);
        thread.start();
        
        try {
            thread.join(); // Ожидание завершения потока
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Interrupted while waiting for thread", e);
        }
    }

    /**
     * Демонстрация использования CountDownLatch для синхронизации потоков
     */
    public void executeWithCountDownLatch(int numberOfThreads) {
        CountDownLatch latch = new CountDownLatch(numberOfThreads);
        AtomicInteger completed = new AtomicInteger(0);

        log.info("Starting {} threads with CountDownLatch", numberOfThreads);

        for (int i = 0; i < numberOfThreads; i++) {
            final int threadId = i;
            Runnable task = () -> {
                try {
                    log.info("Thread {} started", threadId);
                    Thread.sleep(100);
                    completed.incrementAndGet();
                    log.info("Thread {} completed", threadId);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    latch.countDown(); // Уменьшаем счетчик
                }
            };

            Thread thread = new Thread(task, "latch-thread-" + threadId);
            thread.start();
        }

        try {
            latch.await(); // Ожидаем завершения всех потоков
            log.info("All {} threads completed. Completed tasks: {}", numberOfThreads, completed.get());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Interrupted while waiting for threads", e);
        }
    }

    /**
     * Демонстрация использования Semaphore для ограничения количества одновременных потоков
     */
    public void executeWithSemaphore(int maxConcurrent, int totalTasks) {
        Semaphore semaphore = new Semaphore(maxConcurrent);
        AtomicInteger running = new AtomicInteger(0);
        AtomicInteger completed = new AtomicInteger(0);

        log.info("Starting {} tasks with Semaphore (max concurrent: {})", totalTasks, maxConcurrent);

        for (int i = 0; i < totalTasks; i++) {
            final int taskId = i;
            Runnable task = () -> {
                try {
                    semaphore.acquire(); // Получаем разрешение
                    int current = running.incrementAndGet();
                    log.info("Task {} started ({} running)", taskId, current);

                    Thread.sleep(200); // Имитация работы

                    completed.incrementAndGet();
                    running.decrementAndGet();
                    log.info("Task {} completed ({} running)", taskId, running.get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    semaphore.release(); // Освобождаем разрешение
                }
            };

            Thread thread = new Thread(task, "semaphore-thread-" + taskId);
            thread.start();
        }

        // Ждем завершения всех задач
        while (completed.get() < totalTasks) {
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }

        log.info("All {} tasks completed", completed.get());
    }

    /**
     * Демонстрация использования synchronized блока
     */
    private final Object lockObject = new Object();
    private int synchronizedCounter = 0;

    public void incrementSynchronized() {
        synchronized (lockObject) {
            synchronizedCounter++;
            log.info("Synchronized counter incremented to: {}", synchronizedCounter);
        }
    }

    public int getSynchronizedCounter() {
        synchronized (lockObject) {
            return synchronizedCounter;
        }
    }
}

