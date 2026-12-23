package ru.bmstu.jobs.recruitment;

import java.util.List;
import static ru.bmstu.jobs.ApplicationEvent.Kind.*;
import java.time.Duration;
import ru.bmstu.jobs.JobCache;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.bmstu.jobs.catalog.CatalogService;
import static org.springframework.http.HttpStatus.*;
import static ru.bmstu.jobs.recruitment.RecruitmentDto.*;

@Service
@Transactional(readOnly = true)
class RecruitmentService {
    private final CandidateRepository candidates;
    private final ApplicationRepository applications;
    private final CatalogService catalog;

    private final JobCache cache;
    private final ApplicationOutbox outbox;

    RecruitmentService(CandidateRepository candidates, ApplicationRepository applications,
                       CatalogService catalog, JobCache cache, ApplicationOutbox outbox) {
        this.outbox = outbox;
        this.cache = cache;
        this.candidates = candidates;
        this.applications = applications;
        this.catalog = catalog;
    }

    @Transactional
    public CandidateResponse register(CandidateRequest input) {
        var c = candidates.save(new Candidate(input));
        return new CandidateResponse(c.id, c.name, c.email, List.copyOf(c.skills));
    }

    private Candidate candidate(long id) {
        return candidates.findById(id).orElseThrow(() ->
                new ResponseStatusException(NOT_FOUND, "Кандидат не найден"));
    }

    @Transactional
    public ApplicationResponse submit(ApplicationRequest input) {
        var person = candidate(input.candidateId());
        // Блокировка вакансии сохраняется до завершения общей транзакции.
        var vacancy = catalog.requireActive(input.vacancyId());
        if (applications.existsByCandidateIdAndVacancyId(person.id, vacancy.getId())) {
            throw new ResponseStatusException(CONFLICT, "Отклик уже отправлен");
        }
        var application = applications.save(new Application(person, vacancy, input.letter()));
        outbox.enqueue(application, ApplicationSubmitted);
        return response(application);
    }

    public ApplicationResponse find(long id) {
        return cache.read("jobs:application:" + id, Duration.ofMinutes(1), ApplicationResponse.class,
                () -> response(applications.findById(id).orElseThrow(() ->
                        new ResponseStatusException(NOT_FOUND, "Отклик не найден"))));
    }

    public List<ApplicationResponse> history(long id) {
        candidate(id);
        return applications.findByCandidateIdOrderById(id).stream().map(this::response).toList();
    }

    @Transactional
    public ApplicationResponse review(long id) {
        var a = applications.findLockedById(id).orElseThrow(() ->
                new ResponseStatusException(NOT_FOUND, "Отклик не найден"));
        if (a.status == State.REVIEWED) return response(a);
        a.status = State.REVIEWED;
        outbox.enqueue(a, ApplicationReviewed);
        cache.invalidateAfterCommit("jobs:application:" + id);
        return response(a);
    }

    private ApplicationResponse response(Application a) {
        return new ApplicationResponse(a.id, a.candidate.getId(), a.vacancy.getId(), a.letter,
                a.submittedAt, a.status);
    }
}
