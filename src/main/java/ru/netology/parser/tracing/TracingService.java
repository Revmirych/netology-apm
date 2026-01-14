package ru.netology.parser.tracing;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Scope;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Сервис для распределенного трейсинга с использованием OpenTelemetry
 */
@Service
public class TracingService {

    private static final Logger log = LoggerFactory.getLogger(TracingService.class);
    private final Tracer tracer;

    @Autowired
    public TracingService(OpenTelemetry openTelemetry) {
        this.tracer = openTelemetry.getTracer("data-parser", "1.0");
    }

    /**
     * Создание span для парсинга
     */
    public Span startParsingSpan(String url) {
        Span span = tracer.spanBuilder("parse-vacancy")
                .setAttribute("parser.url", url)
                .setAttribute("parser.type", "web")
                .startSpan();
        log.debug("Started parsing span for URL: {}", url);
        return span;
    }

    /**
     * Создание span для сохранения в БД
     */
    public Span startSaveToDbSpan(int count) {
        Span span = tracer.spanBuilder("save-to-database")
                .setAttribute("db.operation", "save")
                .setAttribute("db.entity", "vacancy")
                .setAttribute("db.count", count)
                .startSpan();
        log.debug("Started save-to-db span for {} vacancies", count);
        return span;
    }

    /**
     * Создание span для сохранения в файл
     */
    public Span startSaveToFileSpan(int count) {
        Span span = tracer.spanBuilder("save-to-file")
                .setAttribute("file.operation", "save")
                .setAttribute("file.entity", "vacancy")
                .setAttribute("file.count", count)
                .startSpan();
        log.debug("Started save-to-file span for {} vacancies", count);
        return span;
    }

    /**
     * Создание span для получения вакансий из БД
     */
    public Span startGetFromDbSpan(String filter) {
        Span span = tracer.spanBuilder("get-from-database")
                .setAttribute("db.operation", "select")
                .setAttribute("db.entity", "vacancy")
                .setAttribute("db.filter", filter)
                .startSpan();
        log.debug("Started get-from-db span with filter: {}", filter);
        return span;
    }

    /**
     * Завершение span
     */
    public void endSpan(Span span) {
        if (span != null) {
            span.end();
        }
    }

    /**
     * Завершение span с ошибкой
     */
    public void endSpanWithError(Span span, Exception error) {
        if (span != null) {
            span.recordException(error);
            span.setAttribute("error", true);
            span.setAttribute("error.message", error.getMessage());
            span.end();
        }
    }

    /**
     * Выполнение операции с автоматическим управлением span
     */
    public <T> T executeWithSpan(String spanName, String attributeKey, String attributeValue, 
                                 java.util.function.Supplier<T> operation) {
        Span span = tracer.spanBuilder(spanName)
                .setAttribute(attributeKey, attributeValue)
                .startSpan();
        
        try (Scope scope = span.makeCurrent()) {
            return operation.get();
        } catch (Exception e) {
            span.recordException(e);
            span.setAttribute("error", true);
            span.setAttribute("error.message", e.getMessage());
            throw e;
        } finally {
            span.end();
        }
    }

    /**
     * Выполнение операции с автоматическим управлением span и несколькими атрибутами
     */
    public <T> T executeWithSpan(String spanName, Map<String, String> attributes, 
                                 java.util.function.Supplier<T> operation) {
        io.opentelemetry.api.trace.SpanBuilder spanBuilder = tracer.spanBuilder(spanName);
        for (Map.Entry<String, String> entry : attributes.entrySet()) {
            spanBuilder.setAttribute(entry.getKey(), entry.getValue());
        }
        Span span = spanBuilder.startSpan();
        
        try (Scope scope = span.makeCurrent()) {
            return operation.get();
        } catch (Exception e) {
            span.recordException(e);
            span.setAttribute("error", true);
            span.setAttribute("error.message", e.getMessage());
            throw e;
        } finally {
            span.end();
        }
    }
}
