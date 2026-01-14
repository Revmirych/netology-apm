package ru.netology.parser.config;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.exporter.jaeger.JaegerGrpcSpanExporter;
import io.opentelemetry.sdk.OpenTelemetrySdk;
import io.opentelemetry.sdk.resources.Resource;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.export.BatchSpanProcessor;
import io.opentelemetry.sdk.trace.samplers.Sampler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Конфигурация OpenTelemetry для трейсинга
 */
@Configuration
public class OpenTelemetryConfig {

    @Value("${otel.exporter.jaeger.endpoint:http://localhost:14250}")
    private String jaegerEndpoint;

    @Value("${otel.service.name:data-parser}")
    private String serviceName;

    @Value("${otel.service.version:1.0.0}")
    private String serviceVersion;

    @Bean
    public OpenTelemetry openTelemetry() {
        try {
            Resource resource = Resource.getDefault()
                    .merge(Resource.create(Attributes.builder()
                            .put("service.name", serviceName)
                            .put("service.version", serviceVersion)
                            .put("telemetry.auto.version", "1.31.0")
                            .build()));

            JaegerGrpcSpanExporter spanExporter = JaegerGrpcSpanExporter.builder()
                    .setEndpoint(jaegerEndpoint)
                    .build();

            SdkTracerProvider sdkTracerProvider = SdkTracerProvider.builder()
                    .addSpanProcessor(BatchSpanProcessor.builder(spanExporter).build())
                    .setResource(resource)
                    // Устанавливаем sampler для трассировки всех запросов (в целях диагностики)
                    .setSampler(Sampler.alwaysOn())
                    .build();

            OpenTelemetrySdk openTelemetrySdk = OpenTelemetrySdk.builder()
                    .setTracerProvider(sdkTracerProvider)
                    .buildAndRegisterGlobal();

            return openTelemetrySdk;
        } catch (Exception e) {
            // Если OpenTelemetry не настроен, возвращаем no-op реализацию
            return OpenTelemetry.noop();
        }
    }
}
