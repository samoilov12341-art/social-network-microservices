package ru.skillbox.socialnetwork.common.kafka;

import ru.skillbox.socialnetwork.common.kafka.enums.CommentEventType;

import java.time.LocalDateTime;
import java.util.UUID;

public record CommentEvent(
        UUID eventId,
        UUID authorId,
        UUID receiverId,
        UUID postId,
        UUID postAuthorId,
        UUID commentId,
        UUID parentCommentId,
        String commentText,
        CommentEventType type,
        LocalDateTime createdAt,
        LocalDateTime updateAt,
        Integer commentCountDelete)
{}
