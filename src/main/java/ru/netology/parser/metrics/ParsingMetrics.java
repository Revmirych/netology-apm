package ru.netology.parser.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.Tags;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Компонент для сбора метрик производительности парсинга
 */
@Component
public class ParsingMetrics {

    // Существующие метрики
    private final Counter successfulParsingCounter;
    private final Counter failedParsingCounter;
    private final Counter savedToDbCounter;
    private final Timer parsingTimer;
    private final Timer urlParsingTimer;
    private final AtomicInteger activeParsingTasks;
    private final AtomicLong totalParsedVacancies;
    
    // Новые метрики
    private final Counter processedTasksCounter;
    private final DistributionSummary parsingTimeDistribution;
    private final DistributionSummary vacancyProcessingDistribution;
    private final Map<String, Counter> parserSpecificCounters;
    private final Map<String, Timer> parserSpecificTimers;
    private final MeterRegistry meterRegistry;

    public ParsingMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
        
        // Существующие метрики
        this.successfulParsingCounter = Counter.builder("parser.parsing.successful")
                .description("Количество успешных парсингов")
                .register(meterRegistry);

        this.failedParsingCounter = Counter.builder("parser.parsing.failed")
                .description("Количество ошибочных парсингов")
                .register(meterRegistry);

        this.savedToDbCounter = Counter.builder("parser.saved.to.db")
                .description("Количество записей, сохраненных в базу данных")
                .tag("storage", "database")
                .register(meterRegistry);

        this.parsingTimer = Timer.builder("parser.parsing.duration")
                .description("Общее время выполнения парсинга")
                .register(meterRegistry);
                
        this.urlParsingTimer = Timer.builder("parser.url.parsing.duration")
                .description("Время выполнения парсинга для отдельного URL")
                .register(meterRegistry);

        this.activeParsingTasks = new AtomicInteger(0);
        this.totalParsedVacancies = new AtomicLong(0);
        
        // Новые метрики
        this.processedTasksCounter = Counter.builder("parser.tasks.processed")
                .description("Количество обработанных задач парсинга")
                .register(meterRegistry);
                
        this.parsingTimeDistribution = DistributionSummary.builder("parser.parsing.time.distribution")
                .description("Распределение времени выполнения парсинга")
                .baseUnit("milliseconds")
                .register(meterRegistry);
                
        this.vacancyProcessingDistribution = DistributionSummary.builder("parser.vacancy.processing.distribution")
                .description("Распределение количества обработанных вакансий за одну операцию")
                .baseUnit("vacancies")
                .register(meterRegistry);
                
        this.parserSpecificCounters = new ConcurrentHashMap<>();
        this.parserSpecificTimers = new ConcurrentHashMap<>();
        
        // Регистрация gauge метрик
        Gauge.builder("parser.active.tasks", activeParsingTasks, AtomicInteger::get)
                .description("Количество активных задач парсинга")
                .register(meterRegistry);
                
        Gauge.builder("parser.total.vacancies", totalParsedVacancies, AtomicLong::get)
                .description("Общее количество найденных вакансий")
                .register(meterRegistry);
    }

    public void recordSuccessfulParsing() {
        successfulParsingCounter.increment();
    }

    public void recordFailedParsing() {
        failedParsingCounter.increment();
    }

    public void recordSavedToDb(int count) {
        savedToDbCounter.increment(count);
        totalParsedVacancies.addAndGet(count);
    }

    public Timer.Sample startParsingTimer() {
        activeParsingTasks.incrementAndGet();
        return Timer.start();
    }

    public void recordParsingDuration(Timer.Sample sample) {
        sample.stop(parsingTimer);
        activeParsingTasks.decrementAndGet();
    }
    
    public void recordUrlParsingDuration(Timer.Sample sample, String url) {
        sample.stop(Timer.builder("parser.url.parsing.duration")
                .tag("url", url)
                .register(meterRegistry));
    }

    public void incrementActiveParsingTasks() {
        activeParsingTasks.incrementAndGet();
    }

    public void decrementActiveParsingTasks() {
        activeParsingTasks.decrementAndGet();
    }

    public int getActiveParsingTasks() {
        return activeParsingTasks.get();
    }

    public long getTotalParsedVacancies() {
        return totalParsedVacancies.get();
    }
    
    // Новые методы для дополнительных метрик
    
    /**
     * Записывает обработанную задачу с указанием типа парсера
     */
    public void recordProcessedTask(String parserType) {
        processedTasksCounter.increment();
        getParserSpecificCounter(parserType).increment();
    }
    
    /**
     * Записывает время выполнения операции парсинга
     */
    public void recordParsingTime(long durationMs) {
        parsingTimeDistribution.record(durationMs);
    }
    
    /**
     * Записывает количество обработанных вакансий
     */
    public void recordVacancyProcessing(int count) {
        vacancyProcessingDistribution.record(count);
    }
    
    /**
     * Запускает таймер для конкретного типа парсера
     */
    public Timer.Sample startParserSpecificTimer(String parserType) {
        return Timer.start();
    }
    
    /**
     * Останавливает таймер для конкретного типа парсера
     */
    public void recordParserSpecificDuration(Timer.Sample sample, String parserType) {
        Timer timer = getParserSpecificTimer(parserType);
        sample.stop(timer);
    }
    
    /**
     * Получает или создает счетчик для конкретного типа парсера
     */
    private Counter getParserSpecificCounter(String parserType) {
        return parserSpecificCounters.computeIfAbsent(parserType, type ->
            Counter.builder("parser.type.processed")
                    .description("Количество обработанных задач для типа парсера: " + type)
                    .tag("parser_type", type)
                    .register(meterRegistry)
        );
    }
    
    /**
     * Получает или создает таймер для конкретного типа парсера
     */
    private Timer getParserSpecificTimer(String parserType) {
        return parserSpecificTimers.computeIfAbsent(parserType, type ->
            Timer.builder("parser.type.duration")
                    .description("Время выполнения операций для типа парсера: " + type)
                    .tag("parser_type", type)
                    .register(meterRegistry)
        );
    }
}
