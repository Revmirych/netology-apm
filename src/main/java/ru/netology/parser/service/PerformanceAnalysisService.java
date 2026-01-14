package ru.netology.parser.service;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tags;
import io.micrometer.core.instrument.binder.jvm.JvmMemoryMetrics;

import javax.management.*;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.MemoryUsage;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;


/**
 * Сервис для анализа производительности и управления памятью
 */
@Service
public class PerformanceAnalysisService {

    private static final Logger log = LoggerFactory.getLogger(PerformanceAnalysisService.class);

    private final MeterRegistry meterRegistry;
    private final ru.netology.parser.metrics.ParsingMetrics parsingMetrics;

    @Autowired
    public PerformanceAnalysisService(MeterRegistry meterRegistry, ru.netology.parser.metrics.ParsingMetrics parsingMetrics) {
        this.meterRegistry = meterRegistry;
        this.parsingMetrics = parsingMetrics;
    }

    /**
     * Анализирует влияние парсинга на сборку мусора
     */
    public void analyzeGarbageCollectionImpact() {
        List<GarbageCollectorMXBean> gcBeans = ManagementFactory.getGarbageCollectorMXBeans();
        for (GarbageCollectorMXBean gcBean : gcBeans) {
            log.info("GC Name: {}, Collections: {}, Time: {}ms",
                gcBean.getName(), gcBean.getCollectionCount(), gcBean.getCollectionTime());
            
            // Отправляем метрики в Micrometer
            meterRegistry.counter("gc.collections", Tags.of("gc.name", gcBean.getName())).increment(gcBean.getCollectionCount());
            meterRegistry.timer("gc.collection.time", Tags.of("gc.name", gcBean.getName())).record(gcBean.getCollectionTime(), java.util.concurrent.TimeUnit.MILLISECONDS);
        }
    }

    /**
     * Получает информацию о текущем использовании памяти
     */
    public void analyzeMemoryUsage() {
        MemoryMXBean memoryBean = ManagementFactory.getMemoryMXBean();
        MemoryUsage heapUsage = memoryBean.getHeapMemoryUsage();
        MemoryUsage nonHeapUsage = memoryBean.getNonHeapMemoryUsage();

        log.info("Heap Memory - Used: {} MB, Max: {} MB, Committed: {} MB",
            heapUsage.getUsed() / (1024 * 1024),
            heapUsage.getMax() / (1024 * 1024),
            heapUsage.getCommitted() / (1024 * 1024));

        log.info("Non-Heap Memory - Used: {} MB, Max: {} MB, Committed: {} MB",
            nonHeapUsage.getUsed() / (1024 * 1024),
            nonHeapUsage.getMax() / (1024 * 1024),
            nonHeapUsage.getCommitted() / (1024 * 1024));

        // Отправляем метрики в Micrometer
        meterRegistry.gauge("jvm.memory.used", Tags.of("type", "heap"), heapUsage.getUsed());
        meterRegistry.gauge("jvm.memory.max", Tags.of("type", "heap"), heapUsage.getMax());
        meterRegistry.gauge("jvm.memory.used", Tags.of("type", "nonheap"), nonHeapUsage.getUsed());
        meterRegistry.gauge("jvm.memory.max", Tags.of("type", "nonheap"), nonHeapUsage.getMax());
    }

    /**
     * Определяет частоту вызовов GC
     */
    public void monitorGcFrequency() {
        List<GarbageCollectorMXBean> gcBeans = ManagementFactory.getGarbageCollectorMXBeans();
        for (GarbageCollectorMXBean gcBean : gcBeans) {
            long collections = gcBean.getCollectionCount();
            long time = gcBean.getCollectionTime();
            
            if (collections > 0) {
                double avgTime = (double) time / collections;
                log.info("Average GC time for {}: {} ms", gcBean.getName(), avgTime);
                
                // Записываем среднее время GC в распределение
                meterRegistry.summary("gc.avg.time", Tags.of("gc.name", gcBean.getName()))
                    .record(avgTime);
            }
        }
    }

    /**
     * Находит объекты, занимающие больше всего памяти
     */
    public void identifyMemoryIntensiveObjects() {
        MemoryMXBean memoryBean = ManagementFactory.getMemoryMXBean();
        MemoryUsage heapUsage = memoryBean.getHeapMemoryUsage();

        log.info("Memory Usage Details:");
        log.info("  Init: {} MB", heapUsage.getInit() / (1024 * 1024));
        log.info("  Used: {} MB", heapUsage.getUsed() / (1024 * 1024));
        log.info("  Committed: {} MB", heapUsage.getCommitted() / (1024 * 1024));
        log.info("  Max: {} MB", heapUsage.getMax() / (1024 * 1024));

        // Рассчитываем использование памяти в процентах
        double usedPercent = (double) heapUsage.getUsed() / heapUsage.getMax() * 100;
        log.info("Heap Memory Usage: {:.2f}%", usedPercent);

        // Отправляем метрику использования памяти
        meterRegistry.gauge("jvm.memory.usage.percent", usedPercent);
    }

    /**
     * Анализирует влияние парсинга на сборку мусора
     */
    public void analyzeGarbageCollectionImpactForParsing() {
        log.info("Analyzing GC impact of parsing operations...");
        List<GarbageCollectorMXBean> gcBeans = ManagementFactory.getGarbageCollectorMXBeans();
        for (GarbageCollectorMXBean gcBean : gcBeans) {
            log.info("GC Name: {}, Collections: {}, Time: {}ms",
                gcBean.getName(), gcBean.getCollectionCount(), gcBean.getCollectionTime());
            
            // Отправляем метрики в Micrometer
            meterRegistry.counter("gc.collections", Tags.of("gc.name", gcBean.getName())).increment(gcBean.getCollectionCount());
            meterRegistry.timer("gc.collection.time", Tags.of("gc.name", gcBean.getName())).record(gcBean.getCollectionTime(), java.util.concurrent.TimeUnit.MILLISECONDS);
        }
    }

    /**
     * Определяет, как часто вызывается GC во время парсинга
     */
    public void monitorGcDuringParsing() {
        log.info("Monitoring GC frequency during parsing...");
        List<GarbageCollectorMXBean> gcBeans = ManagementFactory.getGarbageCollectorMXBeans();
        for (GarbageCollectorMXBean gcBean : gcBeans) {
            long collections = gcBean.getCollectionCount();
            long time = gcBean.getCollectionTime();
            
            if (collections > 0) {
                double avgTime = (double) time / collections;
                log.info("Average GC time for {}: {} ms", gcBean.getName(), avgTime);
                log.info("GC {} was called {} times", gcBean.getName(), collections);
                
                // Записываем статистику GC в Micrometer
                meterRegistry.summary("gc.avg.time.during.parsing", Tags.of("gc.name", gcBean.getName()))
                    .record(avgTime);
            } else {
                log.info("GC {} was not called", gcBean.getName());
            }
        }
    }

    /**
     * Выполняет полный анализ производительности
     */
    public void performFullPerformanceAnalysis() {
        log.info("=== Performance Analysis Report ===");
        analyzeGarbageCollectionImpact();
        analyzeMemoryUsage();
        monitorGcFrequency();
        identifyMemoryIntensiveObjects();
        log.info("=== End Performance Analysis Report ===");
    }

    /**
     * Выполняет анализ влияния парсинга на GC и память
     */
    public void performParsingImpactAnalysis() {
        log.info("=== Parsing Impact Analysis Report ===");
        analyzeGarbageCollectionImpactForParsing();
        monitorGcDuringParsing();
        log.info("=== End Parsing Impact Analysis Report ===");
    }

    /**
     * Метод для получения детальной информации о GC
     * Включает информацию о различных типах сборщиков мусора и их статистике
     */
    public void getDetailedGcInfo() {
        List<GarbageCollectorMXBean> gcBeans = ManagementFactory.getGarbageCollectorMXBeans();
        
        log.info("=== Detailed GC Information ===");
        for (GarbageCollectorMXBean gcBean : gcBeans) {
            String gcName = gcBean.getName();
            long collectionCount = gcBean.getCollectionCount();
            long collectionTime = gcBean.getCollectionTime();
            
            // Получаем имена используемых памятей для этого GC
            String[] memoryPoolNames = gcBean.getMemoryPoolNames();
            
            log.info("GC Name: {}", gcName);
            log.info("  Collection Count: {}", collectionCount);
            log.info("  Total Collection Time: {} ms", collectionTime);
            if (collectionCount > 0) {
                double avgTime = (double) collectionTime / collectionCount;
                log.info("  Average Collection Time: {} ms", String.format("%.2f", avgTime));
            }
            log.info("  Associated Memory Pools: {}", String.join(", ", memoryPoolNames));
            
            // Отправляем метрики в Micrometer
            meterRegistry.counter("gc.collections.detail", Tags.of("gc.name", gcName)).increment(collectionCount);
            meterRegistry.timer("gc.collection.time.detail", Tags.of("gc.name", gcName))
                .record(collectionTime, java.util.concurrent.TimeUnit.MILLISECONDS);
            if (collectionCount > 0) {
                meterRegistry.gauge("gc.avg.time.detail", Tags.of("gc.name", gcName),
                    (double) collectionTime / collectionCount);
            }
        }
        log.info("=== End Detailed GC Information ===");
    }

    /**
     * Метод для анализа частоты GC до и после операций парсинга
     * Позволяет определить влияние парсинга на частоту сборок мусора
     */
    public void compareGcFrequencyBeforeAndAfterParsing(Runnable parsingOperation) {
        // Снимаем начальные показания
        Map<String, Long> beforeGcStats = new java.util.HashMap<>();
        List<GarbageCollectorMXBean> gcBeans = ManagementFactory.getGarbageCollectorMXBeans();
        
        for (GarbageCollectorMXBean gcBean : gcBeans) {
            beforeGcStats.put(gcBean.getName(), gcBean.getCollectionCount());
        }
        
        log.info("GC stats before parsing:");
        beforeGcStats.forEach((name, count) -> log.info("  {}: {}", name, count));
        
        // Выполняем операцию парсинга
        parsingOperation.run();
        
        // Снимаем показания после
        Map<String, Long> afterGcStats = new java.util.HashMap<>();
        long totalCollectionsBefore = 0;
        long totalCollectionsAfter = 0;
        
        for (GarbageCollectorMXBean gcBean : gcBeans) {
            long afterCount = gcBean.getCollectionCount();
            afterGcStats.put(gcBean.getName(), afterCount);
            totalCollectionsBefore += beforeGcStats.get(gcBean.getName());
            totalCollectionsAfter += afterCount;
        }
        
        log.info("GC stats after parsing:");
        afterGcStats.forEach((name, count) -> log.info("  {}: {}", name, count));
        
        log.info("GC collections during parsing:");
        afterGcStats.forEach((name, afterCount) -> {
            long beforeCount = beforeGcStats.get(name);
            long duringParsing = afterCount - beforeCount;
            log.info("  {}: {}", name, duringParsing);
            
            // Отправляем метрики в Micrometer
            meterRegistry.counter("gc.collections.during.operation",
                Tags.of("gc.name", name, "operation", "parsing")).increment(duringParsing);
        });
        
        log.info("Total GC collections before: {}, after: {}, during parsing: {}",
            totalCollectionsBefore, totalCollectionsAfter, totalCollectionsAfter - totalCollectionsBefore);
    }

    /**
     * Метод для мониторинга использования памяти до и после GC
     * Позволяет понять эффективность очистки памяти
     */
    public void monitorMemoryUsageAroundGc() {
        MemoryMXBean memoryBean = ManagementFactory.getMemoryMXBean();
        
        // Получаем информацию о памяти до GC
        MemoryUsage heapBefore = memoryBean.getHeapMemoryUsage();
        MemoryUsage nonHeapBefore = memoryBean.getNonHeapMemoryUsage();
        
        log.info("Memory usage before GC trigger:");
        log.info("  Heap - Used: {} MB, Committed: {} MB, Max: {} MB",
            heapBefore.getUsed() / (1024 * 1024),
            heapBefore.getCommitted() / (1024 * 1024),
            heapBefore.getMax() / (1024 * 1024));
        log.info("  Non-Heap - Used: {} MB, Committed: {} MB, Max: {} MB",
            nonHeapBefore.getUsed() / (1024 * 1024),
            nonHeapBefore.getCommitted() / (1024 * 1024),
            nonHeapBefore.getMax() / (1024 * 1024));
        
        // Принудительно вызываем GC (только для анализа, не рекомендуется в продакшене)
        System.gc();
        
        // Небольшая задержка для завершения GC
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("Interrupted while waiting for GC to complete");
        }
        
        // Получаем информацию о памяти после GC
        MemoryUsage heapAfter = memoryBean.getHeapMemoryUsage();
        MemoryUsage nonHeapAfter = memoryBean.getNonHeapMemoryUsage();
        
        log.info("Memory usage after GC:");
        log.info("  Heap - Used: {} MB, Committed: {} MB, Max: {} MB",
            heapAfter.getUsed() / (1024 * 1024),
            heapAfter.getCommitted() / (1024 * 1024),
            heapAfter.getMax() / (1024 * 1024));
        log.info("  Non-Heap - Used: {} MB, Committed: {} MB, Max: {} MB",
            nonHeapAfter.getUsed() / (1024 * 1024),
            nonHeapAfter.getCommitted() / (1024 * 1024),
            nonHeapAfter.getMax() / (1024 * 1024));
        
        // Вычисляем освобожденную память
        long heapFreed = heapBefore.getUsed() - heapAfter.getUsed();
        long nonHeapFreed = nonHeapBefore.getUsed() - nonHeapAfter.getUsed();
        
        log.info("Memory freed by GC:");
        log.info("  Heap: {} MB", heapFreed / (1024 * 1024));
        log.info("  Non-Heap: {} MB", nonHeapFreed / (1024 * 1024));
        
        // Отправляем метрики в Micrometer
        meterRegistry.gauge("jvm.memory.freed", Tags.of("type", "heap"), heapFreed);
        meterRegistry.gauge("jvm.memory.freed", Tags.of("type", "nonheap"), nonHeapFreed);
    }
}
