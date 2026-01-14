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
public class HhRuParser implements VacancyParser {

    private static final Logger log = LoggerFactory.getLogger(HhRuParser.class);
    private static final Pattern HH_RU_PATTERN = Pattern.compile("https?://(www\\.)?hh\\.ru/vacancy/\\d+");

    @Override
    public boolean supports(String url) {
        return HH_RU_PATTERN.matcher(url).find();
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
            vacancy.setSource("hh.ru");

            // Title
            Element titleElement = doc.selectFirst("h1[data-qa=vacancy-title]");
            if (titleElement != null) {
                vacancy.setTitle(titleElement.text());
            }

            // Company
            Element companyElement = doc.selectFirst("a[data-qa=vacancy-company-name]");
            if (companyElement != null) {
                vacancy.setCompany(companyElement.text());
            }

            // Salary
            Element salaryElement = doc.selectFirst("span[data-qa=vacancy-salary]");
            if (salaryElement != null) {
                vacancy.setSalary(salaryElement.text());
            }

            // City
            Element cityElement = doc.selectFirst("p[data-qa=vacancy-view-location]");
            if (cityElement == null) {
                cityElement = doc.selectFirst("a[data-qa=vacancy-view-link-locations]");
            }
            if (cityElement != null) {
                vacancy.setCity(cityElement.text());
            }

            // Requirements/Description
            Element descriptionElement = doc.selectFirst("div[data-qa=vacancy-description]");
            if (descriptionElement != null) {
                vacancy.setRequirements(descriptionElement.text());
            }

            // Publication date
            Element dateElement = doc.selectFirst("p[class*=vacancy-creation-time]");
            if (dateElement != null) {
                vacancy.setPublicationDate(LocalDateTime.now());
            } else {
                vacancy.setPublicationDate(LocalDateTime.now());
            }

            if (vacancy.getTitle() != null && !vacancy.getTitle().isEmpty()) {
                vacancies.add(vacancy);
            }

        } catch (Exception e) {
            log.error("Error parsing HH.ru URL: {}", url, e);
        }

        return vacancies;
    }
}
