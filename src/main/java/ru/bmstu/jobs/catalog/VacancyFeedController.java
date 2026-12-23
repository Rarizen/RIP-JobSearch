package ru.bmstu.jobs.catalog;

import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.*;
import ru.bmstu.jobs.EventFeed;
import ru.bmstu.jobs.EventFeed.Update;
import static ru.bmstu.jobs.EventFeed.Scope.VACANCY;

@RestController
@RequestMapping("/api/vacancies/{id}/events")
class VacancyFeedController {
    private final EventFeed feed;

    VacancyFeedController(EventFeed feed) {
        this.feed = feed;
    }

    @GetMapping
    Mono<List<Update>> history(@PathVariable long id, @RequestParam(defaultValue = "0") long after) {
        return feed.page(VACANCY, id, after);
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    Flux<ServerSentEvent<Update>> stream(@PathVariable long id,
            @RequestParam(defaultValue = "0") long after,
            @RequestHeader(value = "Last-Event-ID", defaultValue = "0") long last) {
        return feed.stream(VACANCY, id, after < 0 || last < 0 ? -1 : Math.max(after, last));
    }
}
