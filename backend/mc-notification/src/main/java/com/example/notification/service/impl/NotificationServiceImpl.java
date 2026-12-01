package com.example.notification.service.impl;

import com.example.notification.entity.NotificationEntity;
import com.example.notification.entity.NotificationSettingsEntity;
import com.example.notification.exceptions.NotFound;
import com.example.notification.kafka.consumer.KafkaConsumerService;
import com.example.notification.sse.SseService;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;
import ru.skillbox.socialnetwork.common.kafka.enums.NotificationType;
import com.example.notification.mapper.NotificationMapper;
import com.example.notification.mapper.NotificationSettingsMapper;
import com.example.notification.repository.NotificationRepository;
import com.example.notification.repository.NotificationSettingsRepository;
import com.example.notification.security.util.SecurityUtils;
import com.example.notification.service.NotificationService;
import com.example.notification.service.email.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.skillbox.socialnetwork.common.dto.*;
import ru.skillbox.socialnetwork.common.kafka.*;
import ru.skillbox.socialnetwork.common.kafka.enums.PostEventType;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationServiceImpl implements NotificationService {

    private static final Sort NEWEST_FIRST = Sort.by("createdAt").descending();

    private final NotificationRepository notificationRepository;
    private final NotificationSettingsRepository settingsRepository;
    private final EmailService emailService;
    private final SseService sseService;

    @Override
    @Transactional(readOnly = true)
    public NotificationResponse getPage(int page, int size, String sort) {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        Page<NotificationEntity> pageResult = notificationRepository.findAllByUserIdAndIsReadFalse(
                currentUserId,
                PageRequest.of(page, size, resolveNotificationSort(sort)));

        return buildNotificationResponse(pageResult);
    }

    @Override
    @Transactional
    public NotificationResponse markAsReadAll() {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        List<NotificationEntity> notifications = notificationRepository.findByUserIdAndIsReadFalse(currentUserId);
        if (notifications.isEmpty()) {
            return buildNotificationResponse(List.of(), 0, 0);
        }

        notifications.forEach(n -> n.setIsRead(true));
        notificationRepository.saveAll(notifications);

        return buildNotificationResponse(notifications, notifications.size(), 1);
    }

    @Override
    @Transactional
    public NotificationResponse markAsReadNotificationId(UUID notificationId) {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        Optional<NotificationEntity> entity = notificationRepository.findByIdReadFalse(notificationId, currentUserId);

        if (entity.isEmpty()) {
            return buildNotificationResponse(List.of(), 0, 0);
        }
        entity.get().setIsRead(true);

        return buildNotificationResponse(List.of(entity.get()), 1, 1);
    }

    @Override
    @Transactional
    public Integer markAsReadByType(NotificationType type) {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        List<NotificationEntity> entities = notificationRepository.markNotificationsAsRead(currentUserId, type);

        if (entities.isEmpty()) {
            return 0;
        }

        entities.forEach(entity -> entity.setIsRead(true));
        notificationRepository.saveAll(entities);

        return entities.size();
    }

    @Override
    @Transactional
    public Integer markAsReadByAuthorAndType(UUID authorId, NotificationType type) {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        List<NotificationEntity> entities = notificationRepository.findAllNotificationsAsReadFalse(
                authorId,
                currentUserId,
                type);
        if (entities.isEmpty()) {
            return 0;
        }
        entities.forEach(entity -> entity.setIsRead(true));
        notificationRepository.saveAll(entities);

        return entities.size();
    }

    @Override
    @Transactional(readOnly = true)
    public NotificationSettingsDto getSettings() {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        return NotificationSettingsMapper.toDto(findSettingsByUserId(currentUserId));
    }

    @Override
    @Transactional
    public DefaultRs updateSettings(SettingRq rq) {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        NotificationSettingsEntity entity = findSettingsByUserId(currentUserId);

        if (rq != null) {
            applySetting(entity, rq);
        }

        return buildSuccessResponse();
    }

    @Override
    @Transactional(readOnly = true)
    public NotificationCountRs getCount() {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        int count = notificationRepository.countByUserIdAndIsReadFalse(currentUserId);

        CountRs countRs = new CountRs();
        countRs.setCount(count);

        NotificationCountRs rs = new NotificationCountRs();
        rs.setTimeStamp((int) System.currentTimeMillis());
        rs.setData(countRs);
        return rs;
    }

    @Override
    public void handleRecoveryEvent(RecoveryEvent event) {
        if (event == null || event.type() == null) {
            log.warn("Invalid recovery event: {}", event);
            return;
        }

        switch (event.type()) {
            case PASSWORD_RECOVERY -> emailService.sendPasswordRecoveryEmail(event.email(), event.link());
            case EMAIL_RECOVERY -> emailService.sendEmailRecoveryEmail(event.email(), event.link());
            case PASSWORD_CHANGE_CONFIRMATION ->
                    emailService.sendPasswordChangeConfirmationEmail(event.email(), event.link());
            case PASSWORD_CHANGED -> emailService.sendPasswordChangedEmail(event.email());
            case EMAIL_CHANGE_CONFIRMATION ->
                    emailService.sendEmailChangeConfirmationEmail(event.email(), event.link());
            case EMAIL_CHANGED -> emailService.sendEmailChangedEmail(event.email());
            case EMAIL_VERIFICATION_CONFIRMATION ->
                    emailService.sendEmailVerificationConfirmationEmail(
                            event.email(),
                            event.link());
        }
    }

    @Override
    @Transactional
    public void handleUserRegisteredEvent(UserRegisteredEvent event) {
        if (event == null) {
            log.warn("Invalid user registered event: {}", event);
            return;
        }
        if (settingsRepository.existsByUserId(event.userId())) {
            return;
        }
        NotificationSettingsEntity entity = NotificationSettingsMapper.toEntity(event.userId());
        settingsRepository.save(entity);
        emailService.sendWelcomeEmail(event.email(), event.firstName());
    }

    @Override
    public void handleUserBlockedEvent(UserBlockedEvent event) {
        if (event == null) {
            log.warn("Invalid user blocked event: {}", event);
            return;
        }

        emailService.sendAccountBlockedEmail(event.email(), event.reason());
    }

    @Override
    public void handleUserDeletedEvent(UserDeletedEvent event) {
        if (event == null || event.userId() == null) {
            log.warn("Invalid user deleted event: {}", event);
            return;
        }

        List<NotificationEntity> notification = notificationRepository.findAllByAuthorId(event.userId());
        List<UUID> receiverIds = notification
                .stream()
                .map(NotificationEntity::getUserId)
                .distinct()
                .toList();
        receiverIds.forEach(receiverId -> {
            NotificationEvent sseEvent = new NotificationEvent(
                    null,
                    event.userId(),
                    receiverId,
                    null,
                    NotificationType.ACCOUNT_DELETED,
                    null,
                    null,
                    null,
                    null,
                    null);
            sseService.send(receiverId, sseEvent);
        });
        notificationRepository.deleteAll(notification);

        emailService.sendAccountDeletedEmail(event.email());
    }

    @Override
    @Transactional
    public void handleFriendEvent(FriendEvent event) {
        if (event == null || event.authorId() == null || event.userId() == null || event.type() == null) {
            log.warn("Invalid friend event: {}", event);
            return;
        }

        Optional<NotificationSettingsEntity> settingsOptional = settingsRepository.findByUserId(event.userId());
        if (settingsOptional.isEmpty()) {
            throw new NotFound(CodeError.SETTINGS_NOT_FOUND);
        }
        NotificationSettingsEntity settings = settingsOptional.get();

        switch (event.type()) {
            case REQUEST_SENT -> {
                if (settings.getFriendRequest()) {
                    createNotification(
                            null,
                            null,
                            null,
                            event.authorId(),
                            event.userId(),
                            null,
                            NotificationType.FRIEND_REQUEST);
                    return;
                }
                sendTechnicalFriendEvent(event, NotificationType.FRIEND_REQUEST, null);
            }
            case REQUEST_APPROVED -> {
                if (settings.getFriendRequest()) {
                    createNotification(
                            null,
                            null,
                            null,
                            event.authorId(),
                            event.userId(),
                            null,
                            NotificationType.FRIEND_APPROVED);
                    return;
                }
                sendTechnicalFriendEvent(event, NotificationType.FRIEND_APPROVED, null);
            }
            case SUBSCRIBED -> {
                if (settings.getFriendRequest()) {
                    createNotification(
                            null,
                            null,
                            null,
                            event.authorId(),
                            event.userId(),
                            null,
                            NotificationType.SUBSCRIBED);
                    return;
                }
                sendTechnicalFriendEvent(event, NotificationType.SUBSCRIBED, null);
            }
            case UNSUBSCRIBED -> {
                UUID notificationId = deleteNotifications(
                        event.authorId(),
                        event.userId(),
                        NotificationType.SUBSCRIBED);
                sendTechnicalFriendEvent(event, NotificationType.UNSUBSCRIBED, notificationId);
            }
            case FRIEND_DELETED -> {
                UUID notificationId = deleteNotificationByUserPair(
                        event.authorId(),
                        event.userId(),
                        NotificationType.FRIEND_APPROVED);
                sendTechnicalFriendEvent(event, NotificationType.FRIEND_DELETED, notificationId);
            }
            case REQUEST_CANCELLED -> {
                UUID notificationId = deleteNotifications(
                        event.authorId(),
                        event.userId(),
                        NotificationType.FRIEND_REQUEST);
                sendTechnicalFriendEvent(event, NotificationType.REQUEST_CANCELLED, notificationId);
            }
            case BLOCKED -> {
                notificationRepository.deleteByUserPairAndTypes(event.authorId(), List.of(event.userId()), List.of(
                        NotificationType.FRIEND_REQUEST,
                        NotificationType.FRIEND_APPROVED,
                        NotificationType.SUBSCRIBED));
                sendTechnicalFriendEvent(event, NotificationType.BLOCKED, null);
            }
            case UNBLOCKED -> sendTechnicalFriendEvent(event, NotificationType.UNBLOCKED, null);
        }
    }

    @Override
    public void handleDialogEvent(DialogEvent event) {
        if (event == null
                || event.senderId() == null
                || event.receiverId() == null
                || event.dialogId() == null) {
            log.warn("Invalid dialog event: {}", event);
            return;
        }
        Optional<NotificationSettingsEntity> settings = settingsRepository.findByUserId(event.receiverId());
        if (settings.isEmpty()) {
            throw new NotFound(CodeError.SETTINGS_NOT_FOUND);
        }

        if (settings.get().getMessage()) {
            createNotification(
                    event.dialogId(),
                    null,
                    null,
                    event.senderId(),
                    event.receiverId(),
                    event.messagePreview(),
                    NotificationType.MESSAGE);
            return;
        }
        sendTechnicalDialogEvent(event);
    }

    @Override
    public void handlePostEvent(PostEvent event) {
        if (event == null || event.authorId() == null || event.postId() == null) {
            log.warn("Invalid post created event: {}", event);
            return;
        }

        if (event.type() == PostEventType.POST_CREATE) {
            if (event.receivers() == null) {
                throw new NotFound(CodeError.RECIPIENTS_IS_EMPTY);
            }
            Map<UUID, NotificationSettingsEntity> settings = settingsRepository.findAllSettingsInUsers(event.receivers())
                    .stream()
                    .collect(Collectors
                            .toMap(NotificationSettingsEntity::getUserId, setting -> setting));
            event.receivers().forEach(receiverId -> {
                NotificationSettingsEntity userSettings = settings.get(receiverId);
                if (userSettings != null && Boolean.TRUE.equals(userSettings.getPost())) {
                    createNotification(
                            event.postId(),
                            null,
                            null,
                            event.authorId(),
                            receiverId,
                            event.postText(),
                            NotificationType.POST_CREATE);
                }
            });
        }

        switch (event.type()) {
            case POST_REACTION -> {
                if (event.receiverId() == null) {
                    log.warn("POST_REACTION without receiverId: {}", event);
                    return;
                }
                NotificationSettingsEntity settings = settingsRepository.findByUserId(event.receiverId())
                        .orElse(null);
                if (settings != null && Boolean.TRUE.equals(settings.getPostComment())) {
                    createNotification(
                            event.postId(),
                            null,
                            null,
                            event.authorId(),
                            event.receiverId(),
                            event.postText(),
                            NotificationType.POST_REACTION);
                }
            }
            case POST_DELETE -> {
                if (event.receivers() == null || event.receivers().isEmpty()) {
                    return;
                }
                List<NotificationType> types = List.of(
                        NotificationType.POST_CREATE,
                        NotificationType.POST_REACTION,
                        NotificationType.COMMENT_POST_CREATE,
                        NotificationType.COMMENT_COMMENT_CREATE,
                        NotificationType.COMMENT_LIKE);
                List<NotificationEntity> notifications = notificationRepository
                        .findAllByUserIdInAndTargetIdAndNotificationTypeInAndIsReadFalse(
                                event.receivers(),
                                event.postId(),
                                types);
                deleteNotificationsAndSendSse(notifications, NotificationType.POST_DELETE);
            }
            case POST_REACTION_DELETE -> {
                if (event.receiverId() == null) {
                    log.warn("POST_REACTION_DELETE without receiverId: {}", event);
                    return;
                }
                List<NotificationEntity> notifications = notificationRepository
                        .findAllByAuthorIdAndUserIdAndTargetIdAndTargetId2AndNotificationType(
                                event.authorId(),
                                event.receiverId(),
                                event.postId(),
                                null,
                                NotificationType.POST_REACTION);
                deleteNotificationsAndSendSse(notifications, NotificationType.POST_REACTION_DELETE);
            }
        }
    }



    @Override
    public void handleCommentEvent(CommentEvent event) {
        if (event == null
                || event.authorId() == null
                || event.postId() == null
                || event.commentId() == null
                || event.type() == null) {
            log.warn("Invalid comment event: {}", event);
            return;
        }

        log.info(
                "[COMMENT EVENT RECEIVED] eventId={}, type={}, authorId={}, receiverId={}, postId={}, commentId={}, parentCommentId={}",
                event.eventId(),
                event.type(),
                event.authorId(),
                event.receiverId(),
                event.postId(),
                event.commentId(),
                event.parentCommentId()
        );

        switch (event.type()) {
            case POST_COMMENT_CREATED -> {
                if (event.receiverId() == null) {
                    log.warn("POST_COMMENT_CREATED without receiverId: {}", event);
                    return;
                }
                NotificationSettingsEntity settings = settingsRepository
                        .findByUserId(event.receiverId())
                        .orElse(null);

                if (settings != null && Boolean.TRUE.equals(settings.getPostComment())) {
                    createNotification(
                            event.postId(),
                            event.commentId(),
                            event.parentCommentId(),
                            event.authorId(),
                            event.receiverId(),
                            event.commentText(),
                            NotificationType.COMMENT_POST_CREATE);
                }
            }
            case COMMENT_COMMENT_CREATED -> {
                if (event.receiverId() == null) {
                    log.warn("COMMENT_COMMENT_CREATED without receiverId: {}", event);
                    return;
                }
                NotificationSettingsEntity settings = settingsRepository
                        .findByUserId(event.receiverId())
                        .orElse(null);

                if (settings != null && Boolean.TRUE.equals(settings.getCommentComment())) {
                    createNotification(
                            event.postId(),
                            event.commentId(),
                            event.parentCommentId(),
                            event.authorId(),
                            event.receiverId(),
                            event.commentText(),
                            NotificationType.COMMENT_COMMENT_CREATE);
                }
            }
            case COMMENT_LIKE -> {
                if (event.receiverId() == null) {
                    log.warn("COMMENT_LIKE without receiverId: {}", event);
                    return;
                }
                NotificationSettingsEntity settings = settingsRepository
                        .findByUserId(event.receiverId())
                        .orElse(null);
                if (settings != null && Boolean.TRUE.equals(settings.getPostComment())) {
                    createNotification(
                            event.postId(),
                            event.commentId(),
                            event.parentCommentId(),
                            event.authorId(),
                            event.receiverId(),
                            event.commentText(),
                            NotificationType.COMMENT_LIKE);
                }
            }
            case COMMENT_LIKE_DELETE -> {
                if (event.receiverId() == null) {
                    log.warn("COMMENT_LIKE_DELETE without receiverId: {}", event);
                    return;
                }

                log.info(
                        "[COMMENT_LIKE_DELETE] Searching notification: authorId={}, userId={}, postId={}, commentId={}",
                        event.authorId(),
                        event.receiverId(),
                        event.postId(),
                        event.commentId()
                );

                List<NotificationEntity> notifications =
                        notificationRepository.findAllByAuthorIdAndUserIdAndTargetIdAndTargetId2AndNotificationType(
                                event.authorId(),
                                event.receiverId(),
                                event.postId(),
                                event.commentId(),
                                NotificationType.COMMENT_LIKE);

                log.info("[COMMENT_LIKE_DELETE] Found notifications: {}", notifications.size());

                deleteNotificationsAndSendSse(
                        notifications,
                        NotificationType.COMMENT_LIKE_DELETE
                );
            }
            case COMMENT_POST_DELETE, COMMENT_COMMENT_DELETE -> {
                List<NotificationType> types = List.of(
                        NotificationType.COMMENT_POST_CREATE,
                        NotificationType.COMMENT_COMMENT_CREATE,
                        NotificationType.COMMENT_LIKE);

                List<NotificationEntity> notifications = notificationRepository.findAllCommentNotifications(
                        event.postId(),
                        event.commentId(),
                        types);

                log.info(
                        "[COMMENT_DELETE] postId={}, commentId={}, found notifications={}",
                        event.postId(),
                        event.commentId(),
                        notifications.size()
                );

                deleteNotificationsAndSendSse(
                        notifications,
                        NotificationType.COMMENT_DELETE
                );
            }
        }
    }

    private void createNotification(
            UUID targetId1,
            UUID targetId2,
            UUID targetId3,
            UUID authorId,
            UUID userId,
            String content,
            NotificationType type) {

        NotificationEntity entity = NotificationEntity.builder()
                .authorId(authorId)
                .userId(userId)
                .content(content)
                .notificationType(type)
                .isRead(false)
                .createdAt(LocalDateTime.now(ZoneOffset.UTC))
                .targetId(targetId1)
                .targetId2(targetId2)
                .targetId3(targetId3)
                .build();
        NotificationEntity saved = notificationRepository.save(entity);

        OffsetDateTime apiTime = KafkaConsumerService.createOffsetDateTime(saved.getCreatedAt());

        NotificationEvent event = new NotificationEvent(
                saved.getId(),
                saved.getAuthorId(),
                saved.getUserId(),
                saved.getContent(),
                saved.getNotificationType(),
                apiTime,
                targetId1,
                targetId2,
                targetId3,
                null
        );
        sseService.send(userId, event);

        log.info("Notification saved for userId={}, type={}", userId, type);
    }

    private NotificationSettingsEntity findSettingsByUserId(UUID userId) {
        return settingsRepository.findByUserId(userId)
                .orElseThrow(() -> new NotFound(CodeError.SETTINGS_NOT_FOUND));
    }

    private void applySetting(NotificationSettingsEntity entity, SettingRq rq) {
        if (rq.getNotificationType() == null) {
            return;
        }

        Boolean enabled = rq.getEnable();

        switch (rq.getNotificationType()) {
            case FRIEND_REQUEST -> entity.setFriendRequest(enabled);
            case FRIEND_BIRTHDAY -> entity.setFriendBirthday(enabled);
            case POST_COMMENT -> entity.setPostComment(enabled);
            case COMMENT_COMMENT -> entity.setCommentComment(enabled);
            case POST -> entity.setPost(enabled);
            case MESSAGE -> entity.setMessage(enabled);
            case SEND_EMAIL_MESSAGE -> entity.setSendEmailMessage(enabled);
        }
    }

    private NotificationResponse buildNotificationResponse(Page<NotificationEntity> pageResult) {
        return buildNotificationResponse(pageResult.getContent(), Math.toIntExact(pageResult.getTotalElements()), pageResult.getTotalPages());
    }

    private NotificationResponse buildNotificationResponse(List<NotificationEntity> entities, int totalElements, int totalPages) {
        List<NotificationDataRs> notifications = entities.stream().map(NotificationMapper::toDataRs).toList();

        NotificationResponse response = new NotificationResponse();
        response.setNotifications(notifications);
        response.setTotalPages(totalPages);
        response.setTotalElements(totalElements);

        return response;
    }

    private DefaultRs buildSuccessResponse() {
        MessageRs status = new MessageRs();
        status.setMessage(true);

        DefaultRs rs = new DefaultRs();
        rs.setTime(OffsetDateTime.now());
        rs.setStatus(status);

        return rs;
    }

    private Sort resolveNotificationSort(String sort) {
        if (sort == null || sort.isBlank()) {
            return NEWEST_FIRST;
        }

        String[] parts = sort.split(",", 2);
        Sort.Direction direction = parts.length > 1 ? Sort.Direction.fromOptionalString(parts[1].trim()).orElse(Sort.Direction.DESC) : Sort.Direction.DESC;

        return Sort.by(direction, "createdAt");
    }

    private void sendTechnicalFriendEvent(FriendEvent event, NotificationType type, UUID targetId) {
        OffsetDateTime apiTime = KafkaConsumerService.createOffsetDateTime(event.createdAt());
        NotificationEvent sseEvent = new NotificationEvent(
                null,
                event.authorId(),
                event.userId(),
                null,
                type,
                apiTime,
                targetId,
                null,
                null,
                null);
        sseService.send(event.userId(), sseEvent);
    }

    private void sendTechnicalDialogEvent(DialogEvent event) {
        OffsetDateTime apiTime = KafkaConsumerService.createOffsetDateTime(event.createdAt());
        NotificationEvent sseEvent = new NotificationEvent(
                null,
                event.senderId(),
                event.receiverId(),
                event.messagePreview(),
                NotificationType.MESSAGE,
                apiTime,
                event.dialogId(),
                null,
                null,
                null);
        sseService.send(event.receiverId(), sseEvent);
    }

    private UUID deleteNotifications(UUID authorId, UUID userId, NotificationType type) {
        Optional<NotificationEntity> notification =
                notificationRepository.findFirstByAuthorIdAndUserIdAndNotificationTypeOrderByCreatedAtDesc(
                        authorId,
                        userId,
                        type);

        if (notification.isEmpty()) {
            return null;
        }

        UUID notificationId = notification.get().getId();
        notificationRepository.delete(notification.get());

        return notificationId;
    }

    private UUID deleteNotificationByUserPair(UUID firstUserId, UUID secondUserId, NotificationType type) {
        List<NotificationEntity> notifications = notificationRepository.findByUserPairAndType(
                        firstUserId,
                        secondUserId,
                        type);

        if (notifications.isEmpty()) {
            return null;
        }

        NotificationEntity notification = notifications.getFirst();
        UUID notificationId = notification.getId();
        notificationRepository.delete(notification);

        return notificationId;
    }

    private void deleteNotificationsAndSendSse(List<NotificationEntity> notifications, NotificationType technicalType) {
        if (notifications == null || notifications.isEmpty()) {
            return;
        }

        notificationRepository.deleteAll(notifications);

        Runnable sendEvents = () -> {
            OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

            for (NotificationEntity notification : notifications) {
                NotificationEvent event = new NotificationEvent(
                        notification.getId(),
                        notification.getAuthorId(),
                        notification.getUserId(),
                        null,
                        technicalType,
                        now,
                        notification.getTargetId(),
                        notification.getTargetId2(),
                        notification.getTargetId3(),
                        null
                );

                sseService.send(notification.getUserId(), event);
            }
        };

        if (TransactionSynchronizationManager.isActualTransactionActive()
                && TransactionSynchronizationManager.isSynchronizationActive()) {

            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            sendEvents.run();
                        }
                    }
            );

        } else {
            sendEvents.run();
        }
    }
}
