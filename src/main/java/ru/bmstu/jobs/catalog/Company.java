package ru.bmstu.jobs.catalog;

import jakarta.persistence.*;

@Entity
@Table(name = "companies")
class Company {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    String name;
    String description;
    String website;

    protected Company() {}
    public Long getId() { return id; }

    Company(CatalogDto.CompanyRequest request) {
        name = request.name();
        description = request.description();
        website = request.website();
    }
}
