package ru.netology.parser.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.context.Scope;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.netology.parser.entity.Vacancy;
import ru.netology.parser.metrics.ParsingMetrics;
import ru.netology.parser.repository.VacancyRepository;
import ru.netology.parser.tracing.TracingService;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

@Service
@Transactional
public class VacancyService {

    private final VacancyRepository vacancyRepository;
    private final ParsingMetrics parsingMetrics;
    private final TracingService tracingService;
    private final Counter vacancyQueryCounter;
    private final DistributionSummary queryResultsDistribution;
    private final Timer queryExecutionTimer;

    public VacancyService(VacancyRepository vacancyRepository, ParsingMetrics parsingMetrics, MeterRegistry meterRegistry, TracingService tracingService) {
        this.vacancyRepository = vacancyRepository;
        this.parsingMetrics = parsingMetrics;
        this.tracingService = tracingService;
        
        // Создание новых метрик для работы с вакансиями
        this.vacancyQueryCounter = Counter.builder("vacancy.queries")
                .description("Количество запросов к данным вакансий")
                .register(meterRegistry);
                
        this.queryResultsDistribution = DistributionSummary.builder("vacancy.query.results")
                .description("Распределение количества результатов поиска вакансий")
                .baseUnit("vacancies")
                .register(meterRegistry);
                
        this.queryExecutionTimer = Timer.builder("vacancy.query.execution.time")
                .description("Время выполнения запросов к данным вакансий")
                .register(meterRegistry);
    }

    public Page<Vacancy> getAllVacancies(int page, int size, String sortBy, String sortDir) throws Exception {
        Span span = tracingService.startGetFromDbSpan("all_vacancies");
        span.setAttribute("page.number", page);
        span.setAttribute("page.size", size);
        span.setAttribute("sort.field", sortBy);
        span.setAttribute("sort.direction", sortDir);
        vacancyQueryCounter.increment();
        
        try (Scope scope = span.makeCurrent()) {
            return queryExecutionTimer.recordCallable(() -> {
                // Используем Pageable для эффективной пагинации на уровне базы данных
                // Это позволяет избежать загрузки всех данных в память и улучшает производительность
                Sort sort = sortDir.equalsIgnoreCase("desc")
                        ? Sort.by(sortBy).descending()
                        : Sort.by(sortBy).ascending();
                
                Pageable pageable = PageRequest.of(page, size, sort);
                Page<Vacancy> result = vacancyRepository.findAll(pageable);
                
                queryResultsDistribution.record(result.getContent().size());
                return result;
            });
        } catch (Exception e) {
            tracingService.endSpanWithError(span, e);
            throw e;
        } finally {
            tracingService.endSpan(span);
        }
    }

    public List<Vacancy> getAllVacanciesParallel(String sortBy, String sortDir) throws Exception {
        Span span = tracingService.startGetFromDbSpan("all_vacancies_parallel");
        span.setAttribute("sort.field", sortBy);
        span.setAttribute("sort.direction", sortDir);
        vacancyQueryCounter.increment();
        
        try (Scope scope = span.makeCurrent()) {
            return queryExecutionTimer.recordCallable(() -> {
                List<Vacancy> allVacancies = vacancyRepository.findAll();
                
                queryResultsDistribution.record(allVacancies.size());
                
                Comparator<Vacancy> comparator = getComparator(sortBy);
                if (sortDir.equalsIgnoreCase("desc")) {
                    comparator = comparator.reversed();
                }
                
                // Используем parallelStream() для распараллеливания сортировки
                // Это может улучшить производительность при работе с большим объемом данных
                // за счет использования нескольких ядер процессора
                return allVacancies.parallelStream()
                        .sorted(comparator)
                        .collect(Collectors.toList());
            });
        } catch (Exception e) {
            tracingService.endSpanWithError(span, e);
            throw e;
        } finally {
            tracingService.endSpan(span);
        }
    }

    private Comparator<Vacancy> getComparator(String sortBy) {
        return switch (sortBy.toLowerCase()) {
            case "title" -> Comparator.comparing(Vacancy::getTitle, Comparator.nullsLast(Comparator.naturalOrder()));
            case "company" -> Comparator.comparing(Vacancy::getCompany, Comparator.nullsLast(Comparator.naturalOrder()));
            case "city" -> Comparator.comparing(Vacancy::getCity, Comparator.nullsLast(Comparator.naturalOrder()));
            case "salary" -> Comparator.comparing(Vacancy::getSalary, Comparator.nullsLast(Comparator.naturalOrder()));
            case "publicationdate" -> Comparator.comparing(Vacancy::getPublicationDate, Comparator.nullsLast(Comparator.naturalOrder()));
            default -> Comparator.comparing(Vacancy::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder()));
        };
    }

    public List<Vacancy> getVacanciesBySource(String source) throws Exception {
        Span span = tracingService.startGetFromDbSpan("by_source");
        span.setAttribute("filter.source", source);
        vacancyQueryCounter.increment();
        
        try (Scope scope = span.makeCurrent()) {
            return queryExecutionTimer.recordCallable(() -> {
                List<Vacancy> result = vacancyRepository.findBySource(source);
                queryResultsDistribution.record(result.size());
                return result;
            });
        } catch (Exception e) {
            tracingService.endSpanWithError(span, e);
            throw e;
        } finally {
            tracingService.endSpan(span);
        }
    }

    public List<Vacancy> getVacanciesByCity(String city) throws Exception {
        Span span = tracingService.startGetFromDbSpan("by_city");
        span.setAttribute("filter.city", city);
        vacancyQueryCounter.increment();
        
        try (Scope scope = span.makeCurrent()) {
            return queryExecutionTimer.recordCallable(() -> {
                List<Vacancy> result = vacancyRepository.findByCity(city);
                queryResultsDistribution.record(result.size());
                return result;
            });
        } catch (Exception e) {
            tracingService.endSpanWithError(span, e);
            throw e;
        } finally {
            tracingService.endSpan(span);
        }
    }

    public long getTotalCount() throws Exception {
        Span span = tracingService.startGetFromDbSpan("total_count");
        try (Scope scope = span.makeCurrent()) {
            return vacancyRepository.count();
        } catch (Exception e) {
            tracingService.endSpanWithError(span, e);
            throw e;
        } finally {
            tracingService.endSpan(span);
        }
    }
}
