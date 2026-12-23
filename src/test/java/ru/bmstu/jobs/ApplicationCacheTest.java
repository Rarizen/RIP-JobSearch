package ru.bmstu.jobs;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ApplicationCacheTest extends ApiTestSupport {
    @Autowired StringRedisTemplate redis;
    @Autowired TransactionTemplate tx;

    @Test void rollbackRetainsCacheAndCommitEvicts() throws Exception {
        long job = create("vacancies", vacancy(create("companies", COMPANY), "ACTIVE"));
        long person = create("candidates", RecruitmentTest.CANDIDATE);
        long id = create("applications", "{\"candidateId\":" + person + ",\"vacancyId\":" + job + "}");
        String url = "/api/applications/" + id;
        String key = "jobs:application:" + id;
        api.perform(get(url)).andExpect(status().isOk());
        assertTrue(redis.getExpire(key) > 0 && redis.getExpire(key) <= 60);
        tx.executeWithoutResult(transaction -> {
            try {
                api.perform(patch(url + "/review")).andExpect(status().isOk());
                transaction.setRollbackOnly();
            } catch (Exception e) {
                throw new AssertionError(e);
            }
        });
        assertTrue(redis.hasKey(key));
        api.perform(patch(url + "/review")).andExpect(status().isOk());
        assertFalse(redis.hasKey(key));
        api.perform(get(url)).andExpect(status().isOk());
        assertEquals("REVIEWED", json.readTree(redis.opsForValue().get(key)).get("status").asText());
    }
}
