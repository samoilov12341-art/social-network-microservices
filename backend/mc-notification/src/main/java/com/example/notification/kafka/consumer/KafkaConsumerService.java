package com.example.notification.kafka.consumer;

import com.example.notification.kafka.topics.KafkaTopics;
import com.example.notification.service.NotificationService;
import com.example.notification.sse.SseService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import ru.skillbox.socialnetwork.common.kafka.*;
import ru.skillbox.socialnetwork.common.kafka.enums.NotificationType;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Service
@RequiredArgsConstructor
@Slf4j
public class KafkaConsumerService {

    private final NotificationService notificationService;
    private final SseService sseService;


    @KafkaListener(topics = KafkaTopics.USER_REGISTERED, groupId = "notification-group")
    public void handleUserRegisteredEvent(UserRegisteredEvent event) {
        notificationService.handleUserRegisteredEvent(event);
    }

    @KafkaListener(topics = KafkaTopics.USER_BLOCKED, groupId = "notification-group")
    public void handleUserBlockedEvent(UserBlockedEvent event) {
        notificationService.handleUserBlockedEvent(event);
    }

    @KafkaListener(topics = KafkaTopics.USER_DELETED, groupId = "notification-group")
    public void handleUserDeletedEvent(UserDeletedEvent event) {
        notificationService.handleUserDeletedEvent(event);
    }

    @KafkaListener(topics = KafkaTopics.AUTH_NOTIFICATION_EVENTS, groupId = "notification-group")
    public void handleRecoveryEvent(RecoveryEvent event) {
        notificationService.handleRecoveryEvent(event);
    }


    @KafkaListener(topics = KafkaTopics.FRIEND_EVENTS, groupId = "notification-group")
    public void handleFriendEvent(FriendEvent event) {
        notificationService.handleFriendEvent(event);
    }

    @KafkaListener(topics = KafkaTopics.DIALOG_EVENTS, groupId = "notification-group")
    public void handleDialogEvent(DialogEvent event) {
        notificationService.handleDialogEvent(event);
    }

    @KafkaListener(topics = KafkaTopics.POST_EVENTS, groupId = "notification-group")
    public void handlePostCreatedEvent(PostEvent event) {
        notificationService.handlePostEvent(event);
    }

    @KafkaListener(topics = KafkaTopics.COMMENT_EVENTS, groupId = "notification-group")
    public void handleCommentEvent(CommentEvent event) {
        notificationService.handleCommentEvent(event);
    }

    @KafkaListener(topics = KafkaTopics.POST_EVENTS, groupId = "profile-realtime-group")
    public void handlePostEventForProfileWall(PostEvent event) {
        if (event == null
                || event.authorId() == null
                || event.postId() == null
                || event.type() == null
                || event.postAuthorId() == null) {
            log.warn("Invalid post event: {}", event);
            return;
        }

        NotificationType notificationType = switch (event.type()) {
            case POST_CREATE -> NotificationType.POST_CREATE;
            case POST_UPDATE -> NotificationType.POST_UPDATE;
            case POST_REACTION -> NotificationType.POST_REACTION;
            case POST_REACTION_DELETE -> NotificationType.POST_REACTION_DELETE;
            case POST_DELETE -> NotificationType.POST_DELETE;
        };

        LocalDateTime eventTime = event.updatedAt() != null
                ? event.updatedAt()
                : event.createdAt();

        OffsetDateTime apiTime = eventTime == null
                ? OffsetDateTime.now(ZoneOffset.UTC)
                : createOffsetDateTime(eventTime);

        sseService.sendToProfileSubscribers(event.postAuthorId(),
                subscriberId -> new NotificationEvent(
                        null,
                        event.authorId(),
                        subscriberId,
                        event.postText(),
                        notificationType,
                        apiTime,
                        event.postId(),
                        null,
                        null,
                        null
                )
        );
    }

    @KafkaListener(topics = KafkaTopics.COMMENT_EVENTS, groupId = "profile-realtime-group")
    public void handleCommentEventForProfileWall(CommentEvent event) {
        if (event == null
                || event.postAuthorId() == null
                || event.postId() == null
                || event.type() == null
                || event.authorId() == null
                || event.commentId() == null) {
            log.warn("Invalid comment event: {}", event);
            return;
        }

        NotificationType notificationType = switch (event.type()) {
            case POST_COMMENT_CREATED -> NotificationType.COMMENT_POST_CREATE;
            case COMMENT_COMMENT_CREATED -> NotificationType.COMMENT_COMMENT_CREATE;
            case COMMENT_UPDATE -> NotificationType.COMMENT_UPDATE;
            case COMMENT_POST_DELETE, COMMENT_COMMENT_DELETE -> NotificationType.COMMENT_DELETE;
            case COMMENT_LIKE -> NotificationType.COMMENT_LIKE;
            case COMMENT_LIKE_DELETE -> NotificationType.COMMENT_LIKE_DELETE;
        };

        LocalDateTime eventTime = event.updateAt() != null
                ? event.updateAt()
                : event.createdAt();

        OffsetDateTime apiTime = eventTime == null
                ? OffsetDateTime.now(ZoneOffset.UTC)
                : createOffsetDateTime(eventTime);

        sseService.sendToProfileSubscribers(event.postAuthorId(),
                subscribedId -> new NotificationEvent(
                        null,
                        event.authorId(),
                        subscribedId,
                        event.commentText(),
                        notificationType,
                        apiTime,
                        event.postId(),
                        event.commentId(),
                        event.parentCommentId(),
                        event.commentCountDelete()
                )
        );
    }

    public static OffsetDateTime createOffsetDateTime(LocalDateTime time) {
        if (time == null) {
            return null;
        }
        ZoneOffset apiOffset = ZoneOffset.ofHours(3);
        return time.atOffset(ZoneOffset.UTC).withOffsetSameInstant(apiOffset);
    }
}
