package ru.bmstu.jobs.catalog;

import java.util.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;

interface VacancyRepository extends JpaRepository<Vacancy, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Vacancy> findLockedById(Long id);
    boolean existsByCompanyId(Long id);
    List<Vacancy> findByTitleContainingIgnoreCaseOrderById(String term);
    List<Vacancy> findByTitleContainingIgnoreCaseAndStatusOrderById(String term, Status status);
}
