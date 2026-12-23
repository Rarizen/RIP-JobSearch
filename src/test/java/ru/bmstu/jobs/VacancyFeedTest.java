package ru.bmstu.jobs;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import reactor.test.StepVerifier;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static ru.bmstu.jobs.EventFeed.Scope.VACANCY;

class VacancyFeedTest extends ApiTestSupport {
    @Autowired EventFeed feed;
    @Autowired JdbcTemplate db;

    @Test void snapshotResumeAndCancel() throws Exception {
        long job = create("vacancies", vacancy(create("companies", COMPANY), "ACTIVE"));
        long person = create("candidates", RecruitmentTest.CANDIDATE);
        long id = create("applications", "{\"candidateId\":" + person + ",\"vacancyId\":" + job + "}");
        api.perform(patch("/api/applications/" + id + "/review")).andExpect(status().isOk());
        KafkaDeliveryTest.await(() -> db.queryForObject(
                "select count(*) from catalog_events where vacancy_id=?", Integer.class, job) == 2);
        String url = "/api/vacancies/" + job + "/events";
        var request = api.perform(get(url)).andExpect(request().asyncStarted()).andReturn();
        var result = api.perform(asyncDispatch(request)).andExpect(status().isOk()).andReturn();
        var events = json.readTree(result.getResponse().getContentAsByteArray());
        assertEquals(2, events.size());
        long first = events.get(0).get("seq").asLong();
        StepVerifier.create(feed.stream(VACANCY, job, first))
                .assertNext(e -> {
                    assertEquals("ApplicationReviewed", e.event());
                    assertEquals(id, e.data().applicationId());
                    assertTrue(e.data().seq() > first);
                }).thenCancel().verify(Duration.ofSeconds(5));
    }
}
