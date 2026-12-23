package ru.bmstu.jobs.catalog;

import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.URL;

final class CatalogDto {
    record CompanyRequest(@NotBlank String name, @NotBlank String description,
                          @NotBlank @URL String website) {}
    record CompanyResponse(long id, String name, String description, String website) {}
    record VacancyRequest(@NotBlank String title, @NotBlank String description,
                          @NotNull @PositiveOrZero Integer salary, @NotBlank String requirements,
                          @NotNull @Positive Long companyId, @NotNull Status status) {}
    record VacancyResponse(long id, String title, String description, int salary,
                           String requirements, long companyId, Status status) {}
}
