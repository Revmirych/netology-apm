package ru.netology.parser.parser;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import ru.netology.parser.entity.Vacancy;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@Component
public class SuperJobParser implements VacancyParser {

    private static final Logger log = LoggerFactory.getLogger(SuperJobParser.class);
    private static final Pattern SUPERJOB_PATTERN = Pattern.compile("https?://(www\\.)?superjob\\.ru/vakansii/[\\w-]+-\\d+\\.html");

    @Override
    public boolean supports(String url) {
        return SUPERJOB_PATTERN.matcher(url).find();
    }

    @Override
    public List<Vacancy> parse(String url) {
        List<Vacancy> vacancies = new ArrayList<>();
        try {
            Document doc = Jsoup.connect(url)
                    .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                    .timeout(10000)
                    .get();

            Vacancy vacancy = new Vacancy();
            vacancy.setSourceUrl(url);
            vacancy.setSource("superjob");

            // Title
            Element titleElement = doc.selectFirst("h1[class*=_1h3uz]");
            if (titleElement == null) {
                titleElement = doc.selectFirst("h1");
            }
            if (titleElement != null) {
                vacancy.setTitle(titleElement.text());
            }

            // Company
            Element companyElement = doc.selectFirst("a[href*=/firma/]");
            if (companyElement == null) {
                companyElement = doc.selectFirst("span[class*=_3nMqD]");
            }
            if (companyElement != null) {
                vacancy.setCompany(companyElement.text());
            }

            // Salary
            Element salaryElement = doc.selectFirst("span[class*=_1h3uz_2t2jT]");
            if (salaryElement == null) {
                salaryElement = doc.selectFirst("span:containsOwn(руб)");
            }
            if (salaryElement != null) {
                vacancy.setSalary(salaryElement.text());
            }

            // City
            Element cityElement = doc.selectFirst("span[class*=_3AZAc]");
            if (cityElement == null) {
                cityElement = doc.selectFirst("a[href*=/vakansii/]");
            }
            if (cityElement != null) {
                vacancy.setCity(cityElement.text());
            }

            // Requirements/Description
            Element descriptionElement = doc.selectFirst("div[class*=f-test-vacancy-description]");
            if (descriptionElement == null) {
                descriptionElement = doc.selectFirst("div[class*=_3MZyX]");
            }
            if (descriptionElement != null) {
                vacancy.setRequirements(descriptionElement.text());
            }

            vacancy.setPublicationDate(LocalDateTime.now());

            if (vacancy.getTitle() != null && !vacancy.getTitle().isEmpty()) {
                vacancies.add(vacancy);
            }

        } catch (Exception e) {
            log.error("Error parsing SuperJob URL: {}", url, e);
        }

        return vacancies;
    }
}
