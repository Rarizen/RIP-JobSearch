package ru.bmstu.jobs;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import static org.junit.jupiter.api.Assertions.*;
import static ru.bmstu.jobs.ApplicationEvent.Kind.*;

class KafkaDeliveryTest extends ApiTestSupport {
    @Autowired KafkaTemplate<String, String> kafka;
    @Autowired JdbcTemplate db;

    static void await(BooleanSupplier done) throws InterruptedException {
        long limit = System.nanoTime() + TimeUnit.SECONDS.toNanos(25);
        while (System.nanoTime() < limit) {
            if (done.getAsBoolean()) return;
            Thread.sleep(100);
        }
        fail("Событие не дошло до потребителя за 25 секунд");
    }

    @Test void duplicateIsCountedOnce() throws Exception {
        // Отрицательные тестовые идентификаторы не пересекаются с ID реальных откликов.
        long id = -Math.max(1, System.nanoTime() & Long.MAX_VALUE);
        var first = new ApplicationEvent(UUID.randomUUID(), ApplicationSubmitted, id, id, id, Instant.now());
        var last = new ApplicationEvent(UUID.randomUUID(), ApplicationReviewed, id, id, id, Instant.now());
        for (var event : new ApplicationEvent[]{first, first, last}) {
            kafka.send(ApplicationEvent.TOPIC, Long.toString(id), json.writeValueAsString(event))
                    .get(15, TimeUnit.SECONDS);
        }
        await(() -> db.queryForObject("select count(*) from catalog_events where event_id=?",
                Integer.class, last.eventId()) == 1);
        assertEquals(2, db.queryForObject("select count(*) from catalog_events where application_id=?",
                Integer.class, id));
    }
}
