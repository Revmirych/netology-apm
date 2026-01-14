package ru.netology.parser.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import ru.netology.parser.entity.Vacancy;
import ru.netology.parser.repository.VacancyRepository;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Сервис для демонстрации фильтрации с использованием Parallel Stream
 */
@Service
public class ParallelStreamFilterService {

    private static final Logger log = LoggerFactory.getLogger(ParallelStreamFilterService.class);
    private final VacancyRepository vacancyRepository;

    public ParallelStreamFilterService(VacancyRepository vacancyRepository) {
        this.vacancyRepository = vacancyRepository;
    }

    /**
     * Фильтрация вакансий по городу с использованием ParallelStream
     */
    public List<Vacancy> filterByCityParallel(String city) {
        log.info("Filtering vacancies by city '{}' using parallel stream", city);
        // Используем parallelStream() для распараллеливания фильтрации
        // Это может улучшить производительность при работе с большим объемом данных
        // за счет использования нескольких ядер процессора
        return vacancyRepository.findAll().parallelStream()
                .filter(v -> v.getCity() != null && v.getCity().equalsIgnoreCase(city))
                .collect(Collectors.toList());
    }

    /**
     * Фильтрация вакансий по источнику с использованием ParallelStream
     */
    public List<Vacancy> filterBySourceParallel(String source) {
        log.info("Filtering vacancies by source '{}' using parallel stream", source);
        return vacancyRepository.findAll().parallelStream()
                .filter(v -> v.getSource() != null && v.getSource().equalsIgnoreCase(source))
                .collect(Collectors.toList());
    }

    /**
     * Фильтрация вакансий с зарплатой с использованием ParallelStream
     */
    public List<Vacancy> filterWithSalaryParallel() {
        log.info("Filtering vacancies with salary using parallel stream");
        return vacancyRepository.findAll().parallelStream()
                .filter(v -> v.getSalary() != null && !v.getSalary().isEmpty())
                .collect(Collectors.toList());
    }

    /**
     * Комплексная фильтрация с использованием ParallelStream
     */
    public List<Vacancy> complexFilterParallel(String city, String source, boolean withSalary) {
        log.info("Complex filtering: city='{}', source='{}', withSalary={}", city, source, withSalary);
        return vacancyRepository.findAll().parallelStream()
                .filter(v -> city == null || (v.getCity() != null && v.getCity().equalsIgnoreCase(city)))
                .filter(v -> source == null || (v.getSource() != null && v.getSource().equalsIgnoreCase(source)))
                .filter(v -> !withSalary || (v.getSalary() != null && !v.getSalary().isEmpty()))
                .collect(Collectors.toList());
    }

    /**
     * Подсчет вакансий по городу с использованием ParallelStream
     */
    public long countByCityParallel(String city) {
        // Используем parallelStream() для распараллеливания подсчета
        // Это может улучшить производительность при работе с большим объемом данных
        // за счет использования нескольких ядер процессора
        return vacancyRepository.findAll().parallelStream()
                .filter(v -> v.getCity() != null && v.getCity().equalsIgnoreCase(city))
                .count();
    }
}

