package ru.netology.parser.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.netology.parser.dto.ParseRequest;
import ru.netology.parser.dto.VacancyResponse;
import ru.netology.parser.entity.Vacancy;
import ru.netology.parser.service.ParallelStreamFilterService;
import ru.netology.parser.service.ParserService;
import ru.netology.parser.service.SimpleThreadService;
import ru.netology.parser.service.VacancyService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ParserController {

    private static final Logger log = LoggerFactory.getLogger(ParserController.class);

    private final ParserService parserService;
    private final VacancyService vacancyService;
    private final ParallelStreamFilterService parallelStreamFilterService;
    private final SimpleThreadService simpleThreadService;

    @Autowired
    public ParserController(ParserService parserService, 
                           VacancyService vacancyService,
                           ParallelStreamFilterService parallelStreamFilterService,
                           SimpleThreadService simpleThreadService) {
        this.parserService = parserService;
        this.vacancyService = vacancyService;
        this.parallelStreamFilterService = parallelStreamFilterService;
        this.simpleThreadService = simpleThreadService;
    }

    @PostMapping("/parse")
    public ResponseEntity<Map<String, String>> parseUrls(@RequestBody ParseRequest request) {
        log.info("Received parse request with {} URLs", request.getUrls().size());
        try {
            parserService.parseUrls(request.getUrls());
            return ResponseEntity.ok(Map.of(
                    "status", "success",
                    "message", "Parsing completed successfully"
            ));
        } catch (Exception e) {
            log.error("Error parsing URLs", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "status", "error",
                            "message", e.getMessage()
                    ));
        }
    }

    @GetMapping("/answer")
    public ResponseEntity<VacancyResponse> getVacancies(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        
        log.info("Getting vacancies - page: {}, size: {}, sortBy: {}, sortDir: {}",
                page, size, sortBy, sortDir);
        
        try {
            Page<Vacancy> vacancyPage = vacancyService.getAllVacancies(page, size, sortBy, sortDir);
            
            VacancyResponse response = new VacancyResponse();
            response.setVacancies(vacancyPage.getContent());
            response.setTotal(vacancyPage.getTotalElements());
            response.setPage(page);
            response.setSize(size);
            response.setTotalPages(vacancyPage.getTotalPages());
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error getting vacancies", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new VacancyResponse());
        }
    }

    @GetMapping("/answer/parallel")
    public ResponseEntity<VacancyResponse> getVacanciesParallel(
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        
        log.info("Getting all vacancies with parallel sorting - sortBy: {}, sortDir: {}",
                sortBy, sortDir);
        
        try {
            List<Vacancy> vacancies = vacancyService.getAllVacanciesParallel(sortBy, sortDir);
            
            VacancyResponse response = new VacancyResponse();
            response.setVacancies(vacancies);
            response.setTotal(vacancies.size());
            response.setPage(0);
            response.setSize(vacancies.size());
            response.setTotalPages(1);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error getting vacancies in parallel", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new VacancyResponse());
        }
    }

    @GetMapping("/answer/source/{source}")
    public ResponseEntity<List<Vacancy>> getVacanciesBySource(@PathVariable String source) {
        log.info("Getting vacancies by source: {}", source);
        try {
            return ResponseEntity.ok(vacancyService.getVacanciesBySource(source));
        } catch (Exception e) {
            log.error("Error getting vacancies by source", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    @GetMapping("/answer/city/{city}")
    public ResponseEntity<List<Vacancy>> getVacanciesByCity(@PathVariable String city) {
        log.info("Getting vacancies by city: {}", city);
        try {
            return ResponseEntity.ok(vacancyService.getVacanciesByCity(city));
        } catch (Exception e) {
            log.error("Error getting vacancies by city", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStats() {
        try {
            long total = vacancyService.getTotalCount();
            return ResponseEntity.ok(Map.of(
                    "totalVacancies", total,
                    "status", "ok"
            ));
        } catch (Exception e) {
            log.error("Error getting stats", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    @GetMapping("/answer/parallel/filter/city/{city}")
    public ResponseEntity<List<Vacancy>> filterByCityParallel(@PathVariable String city) {
        log.info("Filtering vacancies by city '{}' using parallel stream", city);
        return ResponseEntity.ok(parallelStreamFilterService.filterByCityParallel(city));
    }

    @GetMapping("/answer/parallel/filter/source/{source}")
    public ResponseEntity<List<Vacancy>> filterBySourceParallel(@PathVariable String source) {
        log.info("Filtering vacancies by source '{}' using parallel stream", source);
        return ResponseEntity.ok(parallelStreamFilterService.filterBySourceParallel(source));
    }

    @PostMapping("/threads/simple")
    public ResponseEntity<Map<String, String>> executeSimpleThread(@RequestParam String taskName) {
        simpleThreadService.executeSimpleThread(taskName);
        return ResponseEntity.ok(Map.of("status", "completed", "task", taskName));
    }
}
