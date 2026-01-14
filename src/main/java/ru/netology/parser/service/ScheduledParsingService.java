package ru.netology.parser.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ScheduledParsingService {

    private static final Logger log = LoggerFactory.getLogger(ScheduledParsingService.class);

    private final ParserService parserService;
    
    // Примерные URL для автоматического парсинга
    private static final List<String> DEFAULT_URLS = List.of(
            "https://hh.ru/vacancy/12345678",
            "https://www.superjob.ru/vakansii/java-developer-123456.html",
            "https://career.habr.com/vacancies/123456"
    );

    @Autowired
    public ScheduledParsingService(ParserService parserService) {
        this.parserService = parserService;
    }

    @Scheduled(fixedRate = 3600000) // Каждый час
    public void scheduledParse() {
        log.info("Starting scheduled parsing job");
        try {
            parserService.parseUrls(DEFAULT_URLS);
            log.info("Scheduled parsing job completed successfully");
        } catch (Exception e) {
            log.error("Error in scheduled parsing job", e);
        }
    }

    @Scheduled(cron = "0 0 9 * * ?") // Каждый день в 9:00
    public void dailyParse() {
        log.info("Starting daily parsing job");
        try {
            parserService.parseUrls(DEFAULT_URLS);
            log.info("Daily parsing job completed successfully");
        } catch (Exception e) {
            log.error("Error in daily parsing job", e);
        }
    }
}
