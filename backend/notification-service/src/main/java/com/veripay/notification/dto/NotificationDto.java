package com.veripay.notification.dto;

import com.veripay.notification.model.Notice;
import java.time.Instant;
import java.util.UUID;

public final class NotificationDto {
    private NotificationDto() {}

    public record Item(String id, UUID referenceId, String type, String message, Instant createdAt, Instant readAt) {
        public static Item from(Notice n) {
            return new Item(n.id(), n.referenceId(), n.type(), n.message(), n.createdAt(), n.readAt());
        }
    }
}
