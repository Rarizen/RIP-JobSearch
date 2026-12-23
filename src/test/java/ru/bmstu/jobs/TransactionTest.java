package ru.bmstu.jobs;

import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

class TransactionTest extends ApiTestSupport {
    @Autowired JdbcTemplate db;
    @Autowired TransactionTemplate tx;

    @Test void duplicateRace() throws Exception {
        long job = create("vacancies", vacancy(create("companies", COMPANY), "ACTIVE"));
        long person = create("candidates", RecruitmentTest.CANDIDATE);
        var start = new CyclicBarrier(2);
        Callable<Integer> send = () -> {
            start.await(5, TimeUnit.SECONDS);
            return api.perform(post("/api/applications").contentType("application/json")
                    .content("{\"candidateId\":" + person + ",\"vacancyId\":" + job + "}"))
                    .andReturn().getResponse().getStatus();
        };
        try (var pool = Executors.newFixedThreadPool(2)) {
            var a = pool.submit(send);
            var b = pool.submit(send);
            assertEquals(java.util.Set.of(201, 409), java.util.Set.of(a.get(), b.get()));
        }
        assertEquals(1, db.queryForObject("select count(*) from applications where candidate_id=?",
                Integer.class, person));
    }

    @Test void rollbackAlsoRemovesSkills() {
        Long id = tx.execute(status -> {
            try {
                long person = create("candidates", RecruitmentTest.CANDIDATE);
                status.setRollbackOnly();
                return person;
            } catch (Exception e) {
                throw new AssertionError(e);
            }
        });
        assertEquals(0, db.queryForObject("select count(*) from candidates where id=?", Integer.class, id));
        assertEquals(0, db.queryForObject("select count(*) from candidate_skills where candidate_id=?",
                Integer.class, id));
    }
}
