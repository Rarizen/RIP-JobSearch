package ru.bmstu.jobs.catalog;

import java.util.List;
import java.time.Duration;
import ru.bmstu.jobs.JobCache;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;
import static ru.bmstu.jobs.catalog.CatalogDto.*;

@Service
@Transactional(readOnly = true)
public class CatalogService {
    private final CompanyRepository companies;
    private final VacancyRepository vacancies;

    private final JobCache cache;

    CatalogService(CompanyRepository companies, VacancyRepository vacancies, JobCache cache) {
        this.cache = cache;
        this.companies = companies;
        this.vacancies = vacancies;
    }

    @Transactional
    public CompanyResponse createCompany(CompanyRequest input) {
        return response(companies.save(new Company(input)));
    }

    public List<CompanyResponse> companies() {
        return companies.findAll(Sort.by("id")).stream().map(this::response).toList();
    }

    private Company company(long id) {
        return companies.findById(id).orElseThrow(() ->
                new ResponseStatusException(NOT_FOUND, "Компания не найдена"));
    }

    @Transactional
    public void deleteCompany(long id) {
        var owner = company(id);
        if (vacancies.existsByCompanyId(id)) {
            throw new ResponseStatusException(CONFLICT, "У компании есть вакансии");
        }
        companies.delete(owner);
    }

    @Transactional
    public VacancyResponse create(VacancyRequest input) {
        var job = new Vacancy();
        job.change(input, company(input.companyId()));
        return response(vacancies.save(job));
    }

    @Transactional
    public VacancyResponse update(long id, VacancyRequest input) {
        var job = locked(id);
        cache.invalidateAfterCommit("jobs:vacancy:" + id);
        job.change(input, company(input.companyId()));
        return response(job);
    }

    public List<VacancyResponse> search(String query, Status status) {
        var jobs = status == null
                ? vacancies.findByTitleContainingIgnoreCaseOrderById(query.strip())
                : vacancies.findByTitleContainingIgnoreCaseAndStatusOrderById(query.strip(), status);
        return jobs.stream().map(this::response).toList();
    }

    public VacancyResponse find(long id) {
        return cache.read("jobs:vacancy:" + id, Duration.ofMinutes(5), VacancyResponse.class,
                () -> response(vacancies.findById(id).orElseThrow(() ->
                        new ResponseStatusException(NOT_FOUND, "Вакансия не найдена"))));
    }

    private Vacancy locked(long id) {
        return vacancies.findLockedById(id).orElseThrow(() ->
                new ResponseStatusException(NOT_FOUND, "Вакансия не найдена"));
    }

    @Transactional
    public Vacancy requireActive(long id) {
        var job = locked(id);
        if (job.status != Status.ACTIVE) {
            throw new ResponseStatusException(CONFLICT, "Вакансия закрыта");
        }
        return job;
    }

    private CompanyResponse response(Company c) {
        return new CompanyResponse(c.id, c.name, c.description, c.website);
    }

    private VacancyResponse response(Vacancy v) {
        return new VacancyResponse(v.id, v.title, v.description, v.salary,
                v.requirements, v.company.getId(), v.status);
    }
}
