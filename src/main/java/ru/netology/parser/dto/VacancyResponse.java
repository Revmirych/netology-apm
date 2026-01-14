package ru.netology.parser.dto;

import ru.netology.parser.entity.Vacancy;

import java.util.List;

public class VacancyResponse {
    private List<Vacancy> vacancies;
    private long total;
    private int page;
    private int size;
    private int totalPages;

    public VacancyResponse() {
    }

    public VacancyResponse(List<Vacancy> vacancies, long total, int page, int size, int totalPages) {
        this.vacancies = vacancies;
        this.total = total;
        this.page = page;
        this.size = size;
        this.totalPages = totalPages;
    }

    public List<Vacancy> getVacancies() {
        return vacancies;
    }

    public void setVacancies(List<Vacancy> vacancies) {
        this.vacancies = vacancies;
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }

    public int getTotalPages() {
        return totalPages;
    }

    public void setTotalPages(int totalPages) {
        this.totalPages = totalPages;
    }
}
