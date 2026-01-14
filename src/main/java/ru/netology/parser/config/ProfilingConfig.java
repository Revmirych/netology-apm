package ru.netology.parser.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Bean;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.jvm.JvmGcMetrics;
import io.micrometer.core.instrument.binder.jvm.JvmMemoryMetrics;
import io.micrometer.core.instrument.binder.system.ProcessorMetrics;

/**
 * Конфигурация для профилирования и диагностики приложения
 */
@Configuration
public class ProfilingConfig {

    /**
     * Регистрация метрик JVM для мониторинга производительности
     */
    public void registerJvmMetrics(MeterRegistry meterRegistry) {
        // Метрики памяти JVM
        new JvmMemoryMetrics().bindTo(meterRegistry);
        // Метрики сборки мусора
        new JvmGcMetrics().bindTo(meterRegistry);
        // Метрики процессора
        new ProcessorMetrics().bindTo(meterRegistry);
    }
}
