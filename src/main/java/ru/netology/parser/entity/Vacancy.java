package ru.netology.parser.entity;

import jakarta.persistence.*;


import java.time.LocalDateTime;

@Entity
@Table(name = "vacancies", indexes = {
        @Index(name = "idx_source", columnList = "source"),
        @Index(name = "idx_city", columnList = "city"),
        @Index(name = "idx_publication_date", columnList = "publicationDate"),
        @Index(name = "idx_created_at", columnList = "createdAt"),
        @Index(name = "idx_title", columnList = "title"),
        @Index(name = "idx_requirements", columnList = "requirements"),
        @Index(name = "idx_title_city", columnList = "title, city"),
        @Index(name = "idx_city_publication_date", columnList = "city, publicationDate"),
        @Index(name = "idx_source_publication_date", columnList = "source, publicationDate")
})
public class Vacancy {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 500)
    private String title;

    @Column(length = 200)
    private String company;

    @Column(length = 100)
    private String salary;

    @Column(length = 100)
    private String city;

    @Column(length = 2000)
    private String requirements;

    @Column(nullable = false)
    private LocalDateTime publicationDate;

    @Column(nullable = false, length = 500)
    private String sourceUrl;

    @Column(length = 50)
    private String source; // hh.ru, superjob, habr

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Vacancy() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCompany() {
        return company;
    }

    public void setCompany(String company) {
        this.company = company;
    }

    public String getSalary() {
        return salary;
    }

    public void setSalary(String salary) {
        this.salary = salary;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getRequirements() {
        return requirements;
    }

    public void setRequirements(String requirements) {
        this.requirements = requirements;
    }

    public LocalDateTime getPublicationDate() {
        return publicationDate;
    }

    public void setPublicationDate(LocalDateTime publicationDate) {
        this.publicationDate = publicationDate;
    }

    public String getSourceUrl() {
        return sourceUrl;
    }

    public void setSourceUrl(String sourceUrl) {
        this.sourceUrl = sourceUrl;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
