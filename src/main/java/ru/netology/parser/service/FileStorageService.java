package ru.netology.parser.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import ru.netology.parser.entity.Vacancy;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Сервис для сохранения данных в файл с использованием примитивов синхронизации
 */
@Service
public class FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(FileStorageService.class);
    private static final String STORAGE_DIR = "storage";
    private static final String VACANCIES_FILE = "vacancies.json";
    
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
    private final ObjectMapper objectMapper;
    private final Path storagePath;
    private final Path filePath;

    public FileStorageService() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        this.objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        this.storagePath = Paths.get(STORAGE_DIR);
        this.filePath = storagePath.resolve(VACANCIES_FILE);
        createStorageDirectory();
    }

    private void createStorageDirectory() {
        try {
            if (!Files.exists(storagePath)) {
                Files.createDirectories(storagePath);
                log.info("Created storage directory: {}", storagePath.toAbsolutePath());
            }
        } catch (IOException e) {
            log.error("Failed to create storage directory", e);
        }
    }

    /**
     * Сохранение вакансий в файл с использованием блокировки записи
     */
    /**
     * Сохранение вакансий в файл с использованием синхронизации
     * Используется как synchronized метод, так и ReentrantReadWriteLock
     * Это обеспечивает двойную защиту от конкурентного доступа
     * synchronized гарантирует, что только один поток может выполнять этот метод
     * ReentrantReadWriteLock позволяет более гибко управлять доступом к файлу
     */
    public synchronized void saveVacancies(List<Vacancy> vacancies) {
        ReentrantReadWriteLock.WriteLock writeLock = lock.writeLock();
        try {
            writeLock.lock();
            log.info("Saving {} vacancies to file: {}", vacancies.size(), filePath);
            
            // Читаем существующие данные
            List<Vacancy> existingVacancies = loadVacanciesInternal();
            existingVacancies.addAll(vacancies);
            
            // Записываем в файл
            objectMapper.writerWithDefaultPrettyPrinter()
                    .writeValue(filePath.toFile(), existingVacancies);
            
            log.info("Successfully saved {} vacancies to file", existingVacancies.size());
        } catch (IOException e) {
            log.error("Error saving vacancies to file", e);
            throw new RuntimeException("Failed to save vacancies to file", e);
        } finally {
            writeLock.unlock();
        }
    }

    /**
     * Загрузка вакансий из файла с использованием блокировки чтения
     */
    /**
     * Загрузка вакансий из файла с использованием блокировки чтения
     * ReentrantReadWriteLock позволяет нескольким потокам одновременно читать данные
     * при отсутствии записи, что улучшает производительность при частых операциях чтения
     */
    public List<Vacancy> loadVacancies() {
        ReentrantReadWriteLock.ReadLock readLock = lock.readLock();
        try {
            readLock.lock();
            return loadVacanciesInternal();
        } finally {
            readLock.unlock();
        }
    }

    private List<Vacancy> loadVacanciesInternal() {
        try {
            if (!Files.exists(filePath)) {
                return new ArrayList<>();
            }
            
            File file = filePath.toFile();
            if (file.length() == 0) {
                return new ArrayList<>();
            }
            
            Vacancy[] vacancies = objectMapper.readValue(file, Vacancy[].class);
            return new ArrayList<>(List.of(vacancies));
        } catch (IOException e) {
            log.error("Error loading vacancies from file", e);
            return new ArrayList<>();
        }
    }

    /**
     * Сохранение одной вакансии в файл (синхронизированный метод)
     */
    public synchronized void saveVacancy(Vacancy vacancy) {
        List<Vacancy> existing = loadVacancies();
        existing.add(vacancy);
        saveVacancies(existing);
    }

    /**
     * Получение пути к файлу хранилища
     */
    public Path getStoragePath() {
        return filePath;
    }
}

