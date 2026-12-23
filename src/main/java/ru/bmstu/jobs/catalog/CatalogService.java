package ru.bmstu.jobs.catalog;

import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;
import static ru.bmstu.jobs.catalog.CatalogDto.*;

@Service
public class CatalogService {
    private final CatalogRepository repo;

    CatalogService(CatalogRepository repo) {
        this.repo = repo;
    }

    synchronized CompanyResponse createCompany(CompanyRequest input) {
        var company = new Company(repo.nextId(), input.name(), input.description(), input.website());
        repo.save(company);
        return response(company);
    }

    List<CompanyResponse> companies() {
        return repo.companies().stream().sorted(Comparator.comparingLong(Company::id))
                .map(this::response).toList();
    }

    private void checkCompany(long id) {
        if (!repo.hasCompany(id)) throw new ResponseStatusException(NOT_FOUND, "Компания не найдена");
    }

    synchronized void deleteCompany(long id) {
        checkCompany(id);
        if (repo.vacancies().stream().anyMatch(v -> v.companyId() == id)) {
            throw new ResponseStatusException(CONFLICT, "У компании есть вакансии");
        }
        repo.deleteCompany(id);
    }

    synchronized VacancyResponse create(VacancyRequest input) {
        return save(repo.nextId(), input);
    }

    synchronized VacancyResponse update(long id, VacancyRequest input) {
        find(id);
        return save(id, input);
    }

    private VacancyResponse save(long id, VacancyRequest input) {
        checkCompany(input.companyId());
        var vacancy = new Vacancy(id, input.title(), input.description(), input.salary(),
                input.requirements(), input.companyId(), input.status());
        repo.save(vacancy);
        return response(vacancy);
    }

    List<VacancyResponse> search(String query, Status status) {
        String term = query.strip().toLowerCase(Locale.ROOT);
        return repo.vacancies().stream()
                .filter(v -> status == null || v.status() == status)
                .filter(v -> v.title().toLowerCase(Locale.ROOT).contains(term))
                .sorted(Comparator.comparingLong(Vacancy::id)).map(this::response).toList();
    }

    VacancyResponse find(long id) {
        return response(repo.find(id).orElseThrow(() ->
                new ResponseStatusException(NOT_FOUND, "Вакансия не найдена")));
    }

    public void requireActive(long id) {
        if (find(id).status() != Status.ACTIVE) {
            throw new ResponseStatusException(CONFLICT, "Вакансия закрыта");
        }
    }

    private CompanyResponse response(Company c) {
        return new CompanyResponse(c.id(), c.name(), c.description(), c.website());
    }

    private VacancyResponse response(Vacancy v) {
        return new VacancyResponse(v.id(), v.title(), v.description(), v.salary(),
                v.requirements(), v.companyId(), v.status());
    }
}
