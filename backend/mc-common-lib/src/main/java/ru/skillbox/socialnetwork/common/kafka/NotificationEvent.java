package ru.skillbox.socialnetwork.common.kafka;

import ru.skillbox.socialnetwork.common.kafka.enums.NotificationType;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.UUID;

public record NotificationEvent(
        UUID notificationId,
        UUID authorId,
        UUID userId,
        String content,
        NotificationType notificationType,
        OffsetDateTime createdAt,
        UUID targetId,
        UUID targetId2,
        UUID targetId3,
        Integer commentCountDelete)
{}
