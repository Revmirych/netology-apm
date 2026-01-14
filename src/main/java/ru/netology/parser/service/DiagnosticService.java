package ru.netology.parser.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.File;
import java.lang.management.LockInfo;
import java.lang.management.ManagementFactory;
import java.lang.management.MonitorInfo;
import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;

/**
 * Сервис для диагностики и профилирования приложения
 * Работает с thread dumps и heap dumps
 */
@Service
public class DiagnosticService {

    private static final Logger log = LoggerFactory.getLogger(DiagnosticService.class);

    /**
     * Создает thread dump приложения
     */
    public void createThreadDump() {
        log.info("Creating thread dump...");
        ThreadMXBean threadBean = ManagementFactory.getThreadMXBean();
        long[] threadIds = threadBean.getAllThreadIds();

        ThreadInfo[] threadInfos = threadBean.getThreadInfo(threadIds, true, true);
        StringBuilder threadDump = new StringBuilder();
        threadDump.append("Thread Dump Report\n");
        threadDump.append("==================\n\n");

        for (ThreadInfo threadInfo : threadInfos) {
            if (threadInfo != null) {
                threadDump.append("Thread: ").append(threadInfo.getThreadName()).append(" (ID: ").append(threadInfo.getThreadId()).append(")\n");
                threadDump.append(" State: ").append(threadInfo.getThreadState()).append("\n");

                // Добавляем информацию о мониторах и локах
                if (threadInfo.getLockInfo() != null) {
                    LockInfo lockInfo = threadInfo.getLockInfo();
                    threadDump.append(" Lock: ").append(lockInfo.getClassName()).append(".").append(lockInfo.getIdentityHashCode()).append("\n");
                }

                // Добавляем стек вызовов
                StackTraceElement[] stackTrace = threadInfo.getStackTrace();
                for (StackTraceElement element : stackTrace) {
                    threadDump.append("    at ").append(element.toString()).append("\n");
                }

                threadDump.append("\n");
            }
        }

        log.info(threadDump.toString());
        log.info("Thread dump completed.");
    }

    /**
     * Анализирует текущее состояние потоков
     */
    public void analyzeThreadState() {
        log.info("Analyzing thread state...");
        ThreadMXBean threadBean = ManagementFactory.getThreadMXBean();

        log.info("Total threads: {}", threadBean.getThreadCount());
        log.info("Peak thread count: {}", threadBean.getPeakThreadCount());
        log.info("Daemon threads: {}", threadBean.getDaemonThreadCount());
        log.info("Total started threads: {}", threadBean.getTotalStartedThreadCount());

        // Поиск заблокированных потоков
        long[] deadlockedThreads = threadBean.findDeadlockedThreads();
        if (deadlockedThreads != null) {
            log.warn("DEADLOCK DETECTED! {} threads are deadlocked", deadlockedThreads.length);
            ThreadInfo[] deadlockedThreadInfos = threadBean.getThreadInfo(deadlockedThreads);
            for (ThreadInfo threadInfo : deadlockedThreadInfos) {
                log.warn("Deadlocked thread: {}", threadInfo.getThreadName());
            }
        } else {
            log.info("No deadlocks detected.");
        }

        // Поиск потоков в состоянии BLOCKED
        ThreadInfo[] threadInfos = threadBean.getThreadInfo(threadBean.getAllThreadIds());
        int blockedCount = 0;
        for (ThreadInfo threadInfo : threadInfos) {
            if (threadInfo != null && threadInfo.getThreadState() == Thread.State.BLOCKED) {
                blockedCount++;
            }
        }
        log.info("Blocked threads: {}", blockedCount);
    }

    /**
     * Анализирует медленные методы с помощью профилирования
     */
    public void analyzeSlowMethods() {
        log.info("Analyzing slow methods...");
        log.info("Use JFR or VisualVM for detailed method profiling.");
        log.info("JFR recording should already be running based on JVM parameters.");
    }

    /**
     * Создает отчет о производительности
     */
    public void createPerformanceReport() {
        log.info("=== Performance and Diagnostic Report ===");
        analyzeThreadState();
        createThreadDump();
        analyzeSlowMethods();
        log.info("=== End Performance and Diagnostic Report ===");
    }

    /**
     * Имитирует создание heap dump (в реальном приложении потребуется специализированный инструмент)
     */
    public String createHeapDump() {
        log.info("Creating heap dump...");
        // В реальном приложении можно использовать инструменты вроде JProfiler, VisualVM или JFR
        // или вызывать нативные утилиты через Runtime.exec()
        String heapDumpPath = "heap-dump-" + System.currentTimeMillis() + ".hprof";
        log.info("Heap dump would be saved to: {}", heapDumpPath);
        log.info("Use jmap utility to create actual heap dump: jmap -dump:format=b,file={} <pid>", heapDumpPath);
        return heapDumpPath;
    }
}
