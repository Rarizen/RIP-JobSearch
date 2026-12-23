package ru.bmstu.jobs.recruitment;

import java.time.Instant;
import jakarta.persistence.*;
import ru.bmstu.jobs.catalog.Vacancy;

enum State { SUBMITTED, REVIEWED }

@Entity
@Table(name = "applications")
class Application {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    Candidate candidate;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    Vacancy vacancy;
    String letter;
    Instant submittedAt;
    @Enumerated(EnumType.STRING)
    State status;

    protected Application() {}

    Application(Candidate candidate, Vacancy vacancy, String letter) {
        this.candidate = candidate;
        this.vacancy = vacancy;
        this.letter = letter;
        submittedAt = Instant.now();
        status = State.SUBMITTED;
    }
}
