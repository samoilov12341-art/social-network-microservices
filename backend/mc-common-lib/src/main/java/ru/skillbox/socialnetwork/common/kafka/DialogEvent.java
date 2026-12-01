package ru.skillbox.socialnetwork.common.kafka;

import java.time.LocalDateTime;
import java.util.UUID;

public record DialogEvent(UUID eventId,
                          UUID senderId,
                          UUID receiverId,
                          UUID dialogId,
                          UUID messageId,
                          String messagePreview,
                          LocalDateTime createdAt)
{}
