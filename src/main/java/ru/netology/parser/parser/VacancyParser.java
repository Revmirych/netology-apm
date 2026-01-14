package ru.netology.parser.parser;

import ru.netology.parser.entity.Vacancy;

import java.util.List;

public interface VacancyParser {
    List<Vacancy> parse(String url);
    boolean supports(String url);
}

