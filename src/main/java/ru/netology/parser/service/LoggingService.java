package ru.netology.parser.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Сервис для логирования в файл с использованием демон-потока
 */
@Service
public class LoggingService {

    private static final Logger log = LoggerFactory.getLogger(LoggingService.class);
    private static final String LOG_DIR = "logs";
    private static final String LOG_FILE = "parser.log";
    
    /**
     * Используем BlockingQueue для асинхронного логирования
     * LinkedBlockingQueue обеспечивает высокую производительность при многопоточном доступе
     * и позволяет избежать блокировки основного потока при записи логов
     */
    private final BlockingQueue<String> logQueue = new LinkedBlockingQueue<>();
    private final AtomicBoolean running = new AtomicBoolean(false);
    private Thread loggingThread;
    private final Path logPath;

    public LoggingService() {
        this.logPath = Paths.get(LOG_DIR).resolve(LOG_FILE);
        createLogDirectory();
        startLoggingThread();
    }

    private void createLogDirectory() {
        try {
            Path logDir = Paths.get(LOG_DIR);
            if (!Files.exists(logDir)) {
                Files.createDirectories(logDir);
            }
        } catch (IOException e) {
            log.error("Failed to create log directory", e);
        }
    }

    /**
     * Запуск демон-потока для асинхронного логирования
     */
    private void startLoggingThread() {
        running.set(true);
        
        // Создаем демон-поток для логирования
        // Демон-поток автоматически завершается при завершении всех пользовательских потоков
        // Это позволяет не блокировать завершение приложения из-за активного потока логирования
        loggingThread = new Thread(new LoggingRunnable(), "logging-daemon-thread");
        loggingThread.setDaemon(true); // Демон-поток
        loggingThread.start();
        
        log.info("Logging daemon thread started");
    }

    /**
     * Добавление сообщения в очередь для логирования
     */
    public void logToFile(String message) {
        try {
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
            logQueue.put("[" + timestamp + "] " + message);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Interrupted while adding log message", e);
        }
    }

    /**
     * Остановка демон-потока
     */
    public void shutdown() {
        running.set(false);
        loggingThread.interrupt();
    }

    /**
     * Runnable для демон-потока логирования
     */
    private class LoggingRunnable implements Runnable {
        @Override
        public void run() {
            try (FileWriter writer = new FileWriter(logPath.toFile(), true)) {
                while (running.get() || !logQueue.isEmpty()) {
                    try {
                        // Блокирующее получение из очереди с таймаутом
                        String message = logQueue.poll(1, java.util.concurrent.TimeUnit.SECONDS);
                        if (message != null) {
                            writer.write(message + System.lineSeparator());
                            writer.flush();
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    } catch (IOException e) {
                        log.error("Error writing to log file", e);
                    }
                }
            } catch (IOException e) {
                log.error("Error opening log file", e);
            }
            log.info("Logging daemon thread stopped");
        }
    }
}

