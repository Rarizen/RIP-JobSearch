package ru.bmstu.jobs.catalog;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Repository;

record Company(long id, String name, String description, String website) {}
record Vacancy(long id, String title, String description, int salary,
               String requirements, long companyId, Status status) {}
enum Status { ACTIVE, CLOSED }

@Repository
class CatalogRepository {
    private final Map<Long, Company> companies = new ConcurrentHashMap<>();
    private final Map<Long, Vacancy> vacancies = new ConcurrentHashMap<>();
    private final AtomicLong ids = new AtomicLong();

    long nextId() { return ids.incrementAndGet(); }
    void save(Company company) { companies.put(company.id(), company); }
    void save(Vacancy vacancy) { vacancies.put(vacancy.id(), vacancy); }
    Collection<Company> companies() { return List.copyOf(companies.values()); }
    Collection<Vacancy> vacancies() { return List.copyOf(vacancies.values()); }
    boolean hasCompany(long id) { return companies.containsKey(id); }
    Optional<Vacancy> find(long id) { return Optional.ofNullable(vacancies.get(id)); }
    void deleteCompany(long id) { companies.remove(id); }
}
