package ru.bmstu.jobs.catalog;

import jakarta.persistence.*;

enum Status { ACTIVE, CLOSED }

@Entity
@Table(name = "vacancies")
public class Vacancy {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    String title;
    String description;
    int salary;
    String requirements;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    Company company;
    @Enumerated(EnumType.STRING)
    Status status;

    protected Vacancy() {}

    void change(CatalogDto.VacancyRequest input, Company owner) {
        title = input.title();
        description = input.description();
        salary = input.salary();
        requirements = input.requirements();
        company = owner;
        status = input.status();
    }

    public Long getId() { return id; }
}
