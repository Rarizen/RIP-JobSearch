package ru.bmstu.jobs.catalog;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;
import static org.springframework.http.HttpStatus.*;
import static ru.bmstu.jobs.catalog.CatalogDto.*;

@RestController
@RequestMapping("/api")
class CatalogController {
    private final CatalogService service;

    CatalogController(CatalogService service) {
        this.service = service;
    }

    @PostMapping("/companies")
    @ResponseStatus(CREATED)
    CompanyResponse add(@Valid @RequestBody CompanyRequest input) {
        return service.createCompany(input);
    }

    @GetMapping("/companies")
    List<CompanyResponse> companies() {
        return service.companies();
    }

    @DeleteMapping("/companies/{id}")
    @ResponseStatus(NO_CONTENT)
    void delete(@PathVariable long id) {
        service.deleteCompany(id);
    }

    @PostMapping("/vacancies")
    @ResponseStatus(CREATED)
    VacancyResponse post(@Valid @RequestBody VacancyRequest input) {
        return service.create(input);
    }

    @PutMapping("/vacancies/{id}")
    VacancyResponse put(@PathVariable long id, @Valid @RequestBody VacancyRequest input) {
        return service.update(id, input);
    }

    @GetMapping("/vacancies")
    List<VacancyResponse> search(@RequestParam(defaultValue = "") String q,
                                 @RequestParam(required = false) Status status) {
        return service.search(q, status);
    }

    @GetMapping("/vacancies/{id}")
    VacancyResponse get(@PathVariable long id) {
        return service.find(id);
    }
}
