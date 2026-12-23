package ru.bmstu.jobs.recruitment;

import java.util.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;

interface ApplicationRepository extends JpaRepository<Application, Long> {
    List<Application> findByCandidateIdOrderById(Long id);
    boolean existsByCandidateIdAndVacancyId(Long candidateId, Long vacancyId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Application> findLockedById(Long id);
}
