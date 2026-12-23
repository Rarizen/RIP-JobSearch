package ru.bmstu.jobs;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class VacancyCacheTest extends ApiTestSupport {
    @Autowired StringRedisTemplate redis;

    @Test void cacheExpiresAndIsEvictedAfterUpdate() throws Exception {
        long owner = create("companies", COMPANY);
        long id = create("vacancies", vacancy(owner, "ACTIVE"));
        String key = "jobs:vacancy:" + id;
        String url = "/api/vacancies/" + id;
        api.perform(get(url)).andExpect(status().isOk());
        assertTrue(redis.getExpire(key) > 0 && redis.getExpire(key) <= 300);
        api.perform(get(url)).andExpect(status().isOk());
        api.perform(put(url).contentType("application/json").content(vacancy(owner, "CLOSED")))
                .andExpect(status().isOk());
        assertFalse(redis.hasKey(key));
        api.perform(get(url)).andExpect(status().isOk());
        assertEquals("CLOSED", json.readTree(redis.opsForValue().get(key)).get("status").asText());
    }
}
