package ru.bmstu.jobs.catalog;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.Timestamp;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.bmstu.jobs.ApplicationEvent;

@Component
class CatalogEvents {
    private final JdbcTemplate db;
    private final ObjectMapper json;

    CatalogEvents(JdbcTemplate db, ObjectMapper json) {
        this.db = db;
        this.json = json;
    }

    @Bean
    NewTopic applicationsTopic() {
        return TopicBuilder.name(ApplicationEvent.TOPIC).partitions(1).replicas(1).build();
    }

    @KafkaListener(topics = ApplicationEvent.TOPIC)
    @Transactional
    public void receive(String payload) throws JsonProcessingException {
        var e = json.readValue(payload, ApplicationEvent.class);
        // Повторная доставка после фиксации БД и до подтверждения смещения безопасна.
        db.update("""
                insert into catalog_events
                  (event_id, event_type, application_id, vacancy_id, candidate_id, occurred_at)
                values (?, ?, ?, ?, ?, ?) on conflict do nothing
                """, e.eventId(), e.type().name(), e.applicationId(), e.vacancyId(),
                e.candidateId(), Timestamp.from(e.occurredAt()));
    }

    record Stats(long submitted, long reviewed) {}

    Stats stats(long vacancyId) {
        return db.queryForObject("""
                select count(*) filter (where event_type='ApplicationSubmitted'),
                       count(*) filter (where event_type='ApplicationReviewed')
                  from catalog_events where vacancy_id=?
                """, (rs, row) -> new Stats(rs.getLong(1), rs.getLong(2)), vacancyId);
    }
}
