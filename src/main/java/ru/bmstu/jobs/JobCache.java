package ru.bmstu.jobs;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.function.Supplier;
import org.slf4j.*;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.*;

@Component
public class JobCache {
    private static final Logger log = LoggerFactory.getLogger(JobCache.class);
    private final StringRedisTemplate redis;
    private final ObjectMapper json;

    JobCache(StringRedisTemplate redis, ObjectMapper json) {
        this.redis = redis;
        this.json = json;
    }

    public <T> T read(String key, Duration ttl, Class<T> type, Supplier<T> source) {
        try {
            var value = redis.opsForValue().get(key);
            if (value != null) return json.readValue(value, type);
        } catch (DataAccessException | JsonProcessingException e) {
            log.warn("Ошибка чтения кэша {}: {}", key, e.getMessage());
        }
        T result = source.get();
        try {
            redis.opsForValue().set(key, json.writeValueAsString(result), ttl);
        } catch (DataAccessException | JsonProcessingException e) {
            log.warn("Не удалось заполнить кэш {}: {}", key, e.getMessage());
        }
        return result;
    }

    public void invalidateAfterCommit(String key) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    redis.delete(key);
                } catch (DataAccessException e) {
                    log.warn("Ключ {} останется до истечения TTL", key);
                }
            }
        });
    }
}
