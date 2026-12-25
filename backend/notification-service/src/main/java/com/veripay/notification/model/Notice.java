package com.veripay.notification.model;

import java.time.Instant;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("notifications")
@CompoundIndex(name = "inbox", def = "{'userId':1,'createdAt':-1}")
public record Notice(@Id String id, UUID userId, UUID referenceId, String type, String message,
              Instant createdAt, Instant readAt) {}
