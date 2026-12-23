package ru.bmstu.jobs;

import java.time.Instant;
import java.util.UUID;

public record ApplicationEvent(UUID eventId, Kind type, long applicationId,
                               long vacancyId, long candidateId, Instant occurredAt) {
    public static final String TOPIC = "jobs.applications.v1";
    public enum Kind { ApplicationSubmitted, ApplicationReviewed }
}
