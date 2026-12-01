package ru.skillbox.socialnetwork.common.kafka;

import ru.skillbox.socialnetwork.common.dto.FriendDto;
import ru.skillbox.socialnetwork.common.kafka.enums.FriendEventType;

import java.time.LocalDateTime;
import java.util.UUID;

public record FriendEvent(
        UUID eventId,
        UUID authorId,
        UUID userId,
        FriendEventType type,
        LocalDateTime createdAt)
{}
