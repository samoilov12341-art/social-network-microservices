package ru.skillbox.socialnetwork.common.kafka;

import ru.skillbox.socialnetwork.common.kafka.enums.PostEventType;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record PostEvent(
        UUID eventId,
        UUID authorId,
        UUID receiverId,
        UUID postId,
        UUID postAuthorId,
        String postText,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        PostEventType type,
        List<UUID> receivers)
{}
