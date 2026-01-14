package ru.netology.parser.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import ru.netology.parser.repository.VacancyRepository;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@TestPropertySource(locations = "classpath:application-test.properties")
class ParserServiceTest {

    @Autowired
    private ParserService parserService;

    @Autowired
    private VacancyRepository vacancyRepository;

    @Test
    void testParseUrlsWithEmptyList() {
        // When
        assertDoesNotThrow(() -> parserService.parseUrls(List.of()));

        // Then - no exceptions
    }

    @Test
    void testParseUrlsWithInvalidUrls() {
        // Given
        List<String> invalidUrls = List.of("http://invalid-url-12345.com/test");

        // When
        assertDoesNotThrow(() -> parserService.parseUrls(invalidUrls));

        // Then - should handle gracefully
    }
}

