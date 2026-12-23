package ru.bmstu.jobs.recruitment;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.*;
import ru.bmstu.jobs.ApplicationEvent;

@Component
class ApplicationOutbox {
    private final JdbcTemplate db;
    private final ObjectMapper json;
    private final KafkaTemplate<String, String> kafka;

    ApplicationOutbox(JdbcTemplate db, ObjectMapper json, KafkaTemplate<String, String> kafka) {
        this.db = db;
        this.json = json;
        this.kafka = kafka;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void enqueue(Application a, ApplicationEvent.Kind type) {
        var event = new ApplicationEvent(UUID.randomUUID(), type, a.id, a.vacancy.getId(),
                a.candidate.getId(), Instant.now());
        try {
            db.update("insert into event_outbox(event_id, application_id, payload) values (?, ?, ?)",
                    event.eventId(), a.id, json.writeValueAsString(event));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Не удалось сериализовать событие", e);
        }
    }

    private record Pending(long seq, long applicationId, String payload) {}

    // До подтверждения брокера запись остаётся в БД. При сбое возможна повторная отправка.
    @Scheduled(fixedDelayString = "${jobs.outbox.delay:500}")
    @Transactional(rollbackFor = Exception.class)
    public void publish() throws Exception {
        var batch = db.query("""
                select seq, application_id, payload from event_outbox
                order by seq limit 20 for update
                """, (rs, row) -> new Pending(rs.getLong(1), rs.getLong(2), rs.getString(3)));
        for (var item : batch) {
            kafka.send(ApplicationEvent.TOPIC, Long.toString(item.applicationId()), item.payload())
                    .get(15, TimeUnit.SECONDS);
            db.update("delete from event_outbox where seq=?", item.seq());
        }
    }
}
