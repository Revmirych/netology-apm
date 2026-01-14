package ru.netology.parser.service;

import io.micrometer.core.instrument.Timer;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.context.Scope;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.netology.parser.entity.Vacancy;
import ru.netology.parser.metrics.ParsingMetrics;
import ru.netology.parser.parser.VacancyParser;
import ru.netology.parser.repository.VacancyRepository;
import ru.netology.parser.tracing.TracingService;

import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import java.util.ArrayList;
import java.util.concurrent.locks.ReentrantLock;

@Service
@Transactional
public class ParserService {

    private static final Logger log = LoggerFactory.getLogger(ParserService.class);

    private final List<VacancyParser> parsers;
    private final VacancyRepository vacancyRepository;
    private final ExecutorService executorService;
    private final FileStorageService fileStorageService;
    private final LoggingService loggingService;
    private final ParsingMetrics parsingMetrics;
    private final TracingService tracingService;
    private final ReentrantLock queueLock = new ReentrantLock();
    /**
     * Счетчик обработанных URL-адресов. Используется AtomicInteger для обеспечения
     * потокобезопасности без необходимости в синхронизации через synchronized блоки.
     * Это позволяет избежать блокировок при инкременте счетчика из разных потоков.
     */
    private final AtomicInteger processedUrls = new AtomicInteger(0);

    @Autowired
    public ParserService(List<VacancyParser> parsers,
                         VacancyRepository vacancyRepository,
                         @Qualifier("parserExecutorService") ExecutorService executorService,
                         FileStorageService fileStorageService,
                         LoggingService loggingService,
                         ParsingMetrics parsingMetrics,
                         TracingService tracingService) {
        this.parsers = parsers;
        this.vacancyRepository = vacancyRepository;
        this.executorService = executorService;
        this.fileStorageService = fileStorageService;
        this.loggingService = loggingService;
        this.parsingMetrics = parsingMetrics;
        this.tracingService = tracingService;
    }

    public void parseUrls(List<String> urls) {
        Timer.Sample sample = parsingMetrics.startParsingTimer();
        log.info("Starting parsing of {} URLs", urls.size());
        
        Span mainSpan = tracingService.startParsingSpan("parse-urls-batch");
        mainSpan.setAttribute("batch.size", urls.size());
        try (Scope scope = mainSpan.makeCurrent()) {
            // Используем ArrayList для хранения Future задач, так как нам важна скорость добавления элементов
            // и нет необходимости в случайном доступе к элементам списка во время выполнения
            List<Future<List<Vacancy>>> futures = new ArrayList<>();
            
            try {
                // Сначала отправляем все задачи в пул потоков
                // Такой подход позволяет максимально эффективно использовать пул потоков,
                // запуская все задачи параллельно, а затем ожидая их завершения
                for (String url : urls) {
                    Future<List<Vacancy>> future = executorService.submit(() -> parseUrl(url));
                    futures.add(future);
                }

                // Затем ждем завершения всех задач
                for (Future<List<Vacancy>> future : futures) {
                    try {
                        // Уменьшаем таймаут до 10 секунд вместо 30
                        List<Vacancy> vacancies = future.get(10, TimeUnit.SECONDS);
                        // Сохраняем каждую партию вакансий сразу в базу данных
                        saveVacanciesBatch(vacancies);
                        parsingMetrics.recordSuccessfulParsing();
                        parsingMetrics.recordProcessedTask("url_parser");
                    } catch (TimeoutException e) {
                        log.error("Timeout occurred while processing URL", e);
                        future.cancel(true); // Отменяем задачу при таймауте
                        parsingMetrics.recordFailedParsing();
                        parsingMetrics.recordProcessedTask("url_parser");
                    } catch (Exception e) {
                        log.error("Error processing URL", e);
                        parsingMetrics.recordFailedParsing();
                        parsingMetrics.recordProcessedTask("url_parser");
                    }
                }

                log.info("Parsing completed. Processed {} URLs", processedUrls.get());
            } finally {
                // Убедимся, что все задачи завершены
                for (Future<List<Vacancy>> future : futures) {
                    if (!future.isDone() && !future.isCancelled()) {
                        future.cancel(true);
                    }
                }
                parsingMetrics.recordParsingDuration(sample);
            }
        } finally {
            tracingService.endSpan(mainSpan);
        }
    }
    
    private void saveVacanciesBatch(List<Vacancy> vacancies) {
        if (vacancies != null && !vacancies.isEmpty()) {
            // Используем stream() для фильтрации вакансий с валидными заголовками
            // Это позволяет избежать создания промежуточных коллекций и эффективно отфильтровать данные
            List<Vacancy> vacanciesToSave = vacancies.stream()
                    .filter(v -> v.getTitle() != null && !v.getTitle().isEmpty())
                    .collect(Collectors.toList());
            
            if (!vacanciesToSave.isEmpty()) {
                // Трейсинг сохранения в БД
                Span dbSpan = tracingService.startSaveToDbSpan(vacanciesToSave.size());
                try (Scope scope = dbSpan.makeCurrent()) {
                    vacancyRepository.saveAll(vacanciesToSave);
                    parsingMetrics.recordSavedToDb(vacanciesToSave.size());
                    parsingMetrics.recordVacancyProcessing(vacanciesToSave.size());
                    log.info("Saved {} vacancies to database", vacanciesToSave.size());
                } catch (Exception e) {
                    tracingService.endSpanWithError(dbSpan, e);
                    throw e;
                } finally {
                    tracingService.endSpan(dbSpan);
                }
                
                // Сохранение в файл с использованием блокирующих структур
                Span fileSpan = tracingService.startSaveToFileSpan(vacanciesToSave.size());
                try (Scope scope = fileSpan.makeCurrent()) {
                    fileStorageService.saveVacancies(vacanciesToSave);
                    loggingService.logToFile("Saved " + vacanciesToSave.size() + " vacancies to file storage");
                } catch (Exception e) {
                    tracingService.endSpanWithError(fileSpan, e);
                } finally {
                    tracingService.endSpan(fileSpan);
                }
            }
        }
    }

    private List<Vacancy> parseUrl(String url) {
        log.debug("Parsing URL: {}", url);
        processedUrls.incrementAndGet();
        Timer.Sample urlSample = Timer.start();

        Span span = tracingService.startParsingSpan(url);
        try (Scope scope = span.makeCurrent()) {
            for (VacancyParser parser : parsers) {
                if (parser.supports(url)) {
                    String parserType = parser.getClass().getSimpleName().toLowerCase().replace("parser", "");
                    Timer.Sample parserSample = parsingMetrics.startParserSpecificTimer(parserType);
                    
                    List<Vacancy> vacancies = parser.parse(url);
                    
                    parsingMetrics.recordParserSpecificDuration(parserSample, parserType);
                    parsingMetrics.recordVacancyProcessing(vacancies.size());
                    
                    log.debug("Parser {} found {} vacancies from {}",
                            parser.getClass().getSimpleName(), vacancies.size(), url);
                    parsingMetrics.recordUrlParsingDuration(urlSample, url);
                    return vacancies;
                }
            }

            log.warn("No parser found for URL: {}", url);
            parsingMetrics.recordUrlParsingDuration(urlSample, url);
            return List.of();
        } catch (Exception e) {
            tracingService.endSpanWithError(span, e);
            parsingMetrics.recordUrlParsingDuration(urlSample, url);
            throw e;
        } finally {
            tracingService.endSpan(span);
        }
    }
}
