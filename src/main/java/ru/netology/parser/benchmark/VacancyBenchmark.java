package ru.netology.parser.benchmark;

import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.runner.Runner;
import org.openjdk.jmh.runner.RunnerException;
import org.openjdk.jmh.runner.options.Options;
import org.openjdk.jmh.runner.options.OptionsBuilder;
import ru.netology.parser.entity.Vacancy;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * JMH бенчмарк для основных операций с вакансиями (поиск, фильтрация, сортировка)
 */
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
@State(Scope.Benchmark)
@Warmup(iterations = 3, time = 1, timeUnit = TimeUnit.SECONDS)
@Measurement(iterations = 5, time = 1, timeUnit = TimeUnit.SECONDS)
@Fork(1)
public class VacancyBenchmark {

    private List<Vacancy> vacancies;
    private Map<String, List<Vacancy>> vacancyMapByCity;
    private Map<String, List<Vacancy>> vacancyMapBySource;

    @Setup
    public void setup() {
        // Генерируем тестовые данные
        vacancies = new ArrayList<>();
        Random random = new Random(42); // Фиксированный seed для воспроизводимости

        String[] cities = {"Москва", "Санкт-Петербург", "Новосибирск", "Екатеринбург", "Казань", "Нижний Новгород", "Челябинск"};
        String[] sources = {"hh.ru", "superjob.ru", "habr.com"};
        String[] companies = {"Яндекс", "Сбер", "Тинькофф", "Ростелеком", "Газпром", "Ламода", "Ozon"};

        for (int i = 0; i < 50000; i++) {
            Vacancy vacancy = new Vacancy();
            vacancy.setId((long) i);
            vacancy.setTitle("Вакансия " + i);
            vacancy.setCompany(companies[random.nextInt(companies.length)]);
            vacancy.setCity(cities[random.nextInt(cities.length)]);
            vacancy.setSource(sources[random.nextInt(sources.length)]);
            vacancy.setPublicationDate(LocalDateTime.now().minusDays(random.nextInt(30)));
            vacancy.setRequirements("Требования для вакансии " + i);
            vacancy.setSalary((random.nextInt(200000) + 30000) + " руб.");
            vacancy.setSourceUrl("https://example.com/vacancy/" + i);
            vacancies.add(vacancy);
        }

        // Создаем мапы для быстрого поиска
        vacancyMapByCity = vacancies.stream().collect(Collectors.groupingBy(Vacancy::getCity));
        vacancyMapBySource = vacancies.stream().collect(Collectors.groupingBy(Vacancy::getSource));
    }

    /**
     * Бенчмарк для поиска вакансий по городу с использованием стримов
     */
    @Benchmark
    public List<Vacancy> benchmarkFindByCityWithStream() {
        return vacancies.stream()
                .filter(vacancy -> "Москва".equals(vacancy.getCity()))
                .collect(Collectors.toList());
    }

    /**
     * Бенчмарк для поиска вакансий по городу с использованием мапы
     */
    @Benchmark
    public List<Vacancy> benchmarkFindByCityWithMap() {
        return vacancyMapByCity.getOrDefault("Москва", Collections.emptyList());
    }

    /**
     * Бенчмарк для поиска вакансий по источнику с использованием стримов
     */
    @Benchmark
    public List<Vacancy> benchmarkFindBySourceWithStream() {
        return vacancies.stream()
                .filter(vacancy -> "hh.ru".equals(vacancy.getSource()))
                .collect(Collectors.toList());
    }

    /**
     * Бенчмарк для поиска вакансий по источнику с использованием мапы
     */
    @Benchmark
    public List<Vacancy> benchmarkFindBySourceWithMap() {
        return vacancyMapBySource.getOrDefault("hh.ru", Collections.emptyList());
    }

    /**
     * Бенчмарк для фильтрации вакансий по ключевому слову в названии
     */
    @Benchmark
    public List<Vacancy> benchmarkFilterByKeywordInTitle() {
        return vacancies.stream()
                .filter(vacancy -> vacancy.getTitle().toLowerCase().contains("вакансия"))
                .collect(Collectors.toList());
    }

    /**
     * Бенчмарк для фильтрации вакансий по диапазону дат публикации
     */
    @Benchmark
    public List<Vacancy> benchmarkFilterByPublicationDateRange() {
        LocalDateTime start = LocalDateTime.now().minusDays(7);
        LocalDateTime end = LocalDateTime.now();
        return vacancies.stream()
                .filter(vacancy -> vacancy.getPublicationDate().isAfter(start) &&
                        vacancy.getPublicationDate().isBefore(end))
                .collect(Collectors.toList());
    }

    /**
     * Бенчмарк для сортировки вакансий по зарплате
     */
    @Benchmark
    public List<Vacancy> benchmarkSortBySalary() {
        return vacancies.stream()
                .sorted(Comparator.comparing(Vacancy::getSalary))
                .collect(Collectors.toList());
    }

    /**
     * Бенчмарк для сортировки вакансий по дате публикации
     */
    @Benchmark
    public List<Vacancy> benchmarkSortByPublicationDate() {
        return vacancies.stream()
                .sorted(Comparator.comparing(Vacancy::getPublicationDate).reversed())
                .collect(Collectors.toList());
    }

    /**
     * Бенчмарк для группировки вакансий по городу
     */
    @Benchmark
    public Map<String, List<Vacancy>> benchmarkGroupByCity() {
        return vacancies.stream()
                .collect(Collectors.groupingBy(Vacancy::getCity));
    }

    /**
     * Бенчмарк для поиска вакансий с максимальной зарплатой
     */
    @Benchmark
    public Optional<Vacancy> benchmarkFindMaxSalary() {
        return vacancies.stream()
                .max(Comparator.comparing(v -> Integer.parseInt(v.getSalary().replaceAll("[^0-9]", ""))));
    }

    /**
     * Бенчмарк для подсчета количества вакансий по городам
     */
    @Benchmark
    public Map<String, Long> benchmarkCountByCity() {
        return vacancies.stream()
                .collect(Collectors.groupingBy(Vacancy::getCity, Collectors.counting()));
    }

    public static void main(String[] args) throws RunnerException {
        Options opt = new OptionsBuilder()
                .include(VacancyBenchmark.class.getSimpleName())
                .build();

        new Runner(opt).run();
    }
}
