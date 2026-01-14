package ru.netology.parser.tracing;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Scope;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

@SpringBootTest
public class TracingIntegrationTest {

    @Autowired(required = false)
    private OpenTelemetry openTelemetry;

    @Test
    public void testOpenTelemetryConfiguration() {
        // Проверяем, что OpenTelemetry правильно сконфигурирован
        assertNotNull(openTelemetry, "OpenTelemetry should be configured");
        
        Tracer tracer = openTelemetry.getTracer("test", "1.0");
        assertNotNull(tracer, "Tracer should be available");
        
        // Создаем тестовый span
        Span span = tracer.spanBuilder("test-span").startSpan();
        try (Scope scope = span.makeCurrent()) {
            span.setAttribute("test.attribute", "test-value");
            // Выполняем какие-то действия в контексте span
            Thread.sleep(10); // Имитируем работу
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        } finally {
            span.end();
        }
        
        System.out.println("OpenTelemetry tracing is working correctly");
    }
}