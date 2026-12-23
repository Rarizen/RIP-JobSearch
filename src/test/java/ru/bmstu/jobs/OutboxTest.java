package ru.bmstu.jobs;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class OutboxTest extends ApiTestSupport {
    @Autowired JdbcTemplate db;
    @Autowired TransactionTemplate tx;

    @Test void sendAfterCommitOnly() throws Exception {
        long job = create("vacancies", vacancy(create("companies", COMPANY), "ACTIVE"));
        long person = create("candidates", RecruitmentTest.CANDIDATE);
        String body = "{\"candidateId\":" + person + ",\"vacancyId\":" + job + "}";
        Long rolledBack = tx.execute(transaction -> {
            try {
                long id = create("applications", body);
                assertEquals(1, pending(id));
                transaction.setRollbackOnly();
                return id;
            } catch (Exception e) {
                throw new AssertionError(e);
            }
        });
        assertEquals(0, pending(rolledBack));
        long id = create("applications", body);
        for (int i = 0; i < 2; i++) {
            api.perform(patch("/api/applications/" + id + "/review")).andExpect(status().isOk());
        }
        KafkaDeliveryTest.await(() -> pending(id) == 0 &&
                db.queryForObject("select count(*) from catalog_events where application_id=?",
                        Integer.class, id) == 2);
        var stats = api.perform(get("/api/vacancies/" + job + "/stats"))
                .andExpect(status().isOk()).andReturn().getResponse();
        var counts = json.readTree(stats.getContentAsByteArray());
        assertEquals(1, counts.get("submitted").asInt());
        assertEquals(1, counts.get("reviewed").asInt());
    }

    private int pending(long id) {
        return db.queryForObject("select count(*) from event_outbox where application_id=?",
                Integer.class, id);
    }
}
