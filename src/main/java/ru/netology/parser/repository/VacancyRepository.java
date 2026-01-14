package ru.netology.parser.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import ru.netology.parser.entity.Vacancy;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface VacancyRepository extends JpaRepository<Vacancy, Long> {
    Page<Vacancy> findAll(Pageable pageable);

    List<Vacancy> findBySource(String source);

    List<Vacancy> findByCity(String city);

    List<Vacancy> findByPublicationDateBetween(LocalDateTime start, LocalDateTime end);

    @Query("SELECT v FROM Vacancy v WHERE v.title LIKE %:keyword% OR v.requirements LIKE %:keyword%")
    List<Vacancy> findByKeyword(String keyword);
}

