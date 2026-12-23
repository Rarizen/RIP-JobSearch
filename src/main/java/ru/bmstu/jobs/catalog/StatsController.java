package ru.bmstu.jobs.catalog;

import org.springframework.web.bind.annotation.*;

@RestController
class StatsController {
    private final CatalogService catalog;
    private final CatalogEvents events;

    StatsController(CatalogService catalog, CatalogEvents events) {
        this.catalog = catalog;
        this.events = events;
    }

    @GetMapping("/api/vacancies/{id}/stats")
    CatalogEvents.Stats stats(@PathVariable long id) {
        catalog.find(id);
        return events.stats(id);
    }
}
