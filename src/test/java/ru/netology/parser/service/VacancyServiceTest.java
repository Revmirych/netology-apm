package ru.netology.parser.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import ru.netology.parser.entity.Vacancy;
import ru.netology.parser.repository.VacancyRepository;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@TestPropertySource(locations = "classpath:application-test.properties")
class VacancyServiceTest {

    @Autowired
    private VacancyService vacancyService;

    @Autowired
    private VacancyRepository vacancyRepository;

    @BeforeEach
    void setUp() {
        vacancyRepository.deleteAll();
    }

    @Test
    void testGetAllVacancies() {
        // Given
        Vacancy vacancy1 = createVacancy("Java Developer", "Company1", "Moscow");
        Vacancy vacancy2 = createVacancy("Python Developer", "Company2", "SPb");
        vacancyRepository.save(vacancy1);
        vacancyRepository.save(vacancy2);

        // When
        try {
            var result = vacancyService.getAllVacancies(0, 10, "title", "asc");

            // Then
            assertEquals(2, result.getTotalElements());
            assertEquals(2, result.getContent().size());
        } catch (Exception e) {
            fail("Exception occurred: " + e.getMessage());
        }
    }

    @Test
    void testGetVacanciesBySource() {
        // Given
        Vacancy vacancy = createVacancy("Developer", "Company", "Moscow");
        vacancy.setSource("hh.ru");
        vacancyRepository.save(vacancy);

        // When
        try {
            List<Vacancy> result = vacancyService.getVacanciesBySource("hh.ru");

            // Then
            assertEquals(1, result.size());
            assertEquals("hh.ru", result.get(0).getSource());
        } catch (Exception e) {
            fail("Exception occurred: " + e.getMessage());
        }
    }

    @Test
    void testGetTotalCount() {
        // Given
        vacancyRepository.save(createVacancy("Dev1", "C1", "M1"));
        vacancyRepository.save(createVacancy("Dev2", "C2", "M2"));

        // When
        try {
            long count = vacancyService.getTotalCount();

            // Then
            assertEquals(2, count);
        } catch (Exception e) {
            fail("Exception occurred: " + e.getMessage());
        }
    }

    private Vacancy createVacancy(String title, String company, String city) {
        Vacancy vacancy = new Vacancy();
        vacancy.setTitle(title);
        vacancy.setCompany(company);
        vacancy.setCity(city);
        vacancy.setSourceUrl("http://test.com");
        vacancy.setPublicationDate(LocalDateTime.now());
        vacancy.setCreatedAt(LocalDateTime.now());
        return vacancy;
    }
}

