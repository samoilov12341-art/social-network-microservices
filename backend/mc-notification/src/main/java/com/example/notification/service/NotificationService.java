package com.example.notification.service;

import ru.skillbox.socialnetwork.common.dto.*;
import ru.skillbox.socialnetwork.common.kafka.*;
import ru.skillbox.socialnetwork.common.kafka.enums.NotificationType;

import java.util.UUID;

public interface NotificationService {

    NotificationResponse getPage(int page, int size, String sort);

    NotificationResponse markAsReadAll();

    NotificationResponse markAsReadNotificationId(UUID notificationId);

    Integer markAsReadByType(NotificationType type);

    Integer markAsReadByAuthorAndType(UUID authorId, NotificationType type);

    NotificationSettingsDto getSettings();

    DefaultRs updateSettings(SettingRq rq);

    NotificationCountRs getCount();

    void handleUserRegisteredEvent(UserRegisteredEvent event);

    void handleUserBlockedEvent(UserBlockedEvent event);

    void handleUserDeletedEvent(UserDeletedEvent event);

    void handleRecoveryEvent(RecoveryEvent event);

    void handleFriendEvent(FriendEvent event);

    void handleDialogEvent(DialogEvent event);

    void handlePostEvent(PostEvent event);

    void handleCommentEvent(CommentEvent event);
}
