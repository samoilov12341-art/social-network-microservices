package com.example.notification.repository;

import com.example.notification.entity.NotificationEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import ru.skillbox.socialnetwork.common.kafka.enums.NotificationType;

import java.util.*;

public interface NotificationRepository extends JpaRepository<NotificationEntity, UUID> {

    @Query("""
    SELECT n
    FROM NotificationEntity n
    WHERE n.userId = :currentUserId
      AND n.id = :notificationId
      AND n.isRead = false
    """)
    Optional<NotificationEntity> findByIdReadFalse(
            @Param("notificationId") UUID notificationId,
            @Param("currentUserId") UUID currentUserId );

    @Query("""
    SELECT n
    FROM NotificationEntity n
    WHERE n.userId = :currentUserId
      AND n.notificationType = :type
      AND n.isRead = false
    """)
    List<NotificationEntity> markNotificationsAsRead(
            @Param("currentUserId") UUID currentUserId,
            @Param("type") NotificationType type);

    @Query("""
    SELECT n
    FROM NotificationEntity n
    WHERE n.authorId = :authorId
      AND n.userId = :userId
      AND n.notificationType = :type
      AND n.isRead = false
    """)
    List<NotificationEntity> findAllNotificationsAsReadFalse(
            @Param("authorId") UUID authorId,
            @Param("userId") UUID userId,
            @Param("type")NotificationType type);

    @Modifying
    @Transactional
    @Query("""
    DELETE FROM NotificationEntity n
    WHERE (
        (n.authorId = :authorId AND n.userId IN :receiverIds)
        OR
        (n.userId = :authorId AND n.authorId IN :receiverIds)
    )
    AND n.notificationType IN :types
    """)
    void deleteByUserPairAndTypes(
            @Param("authorId") UUID authorId,
            @Param("receiverIds") Collection<UUID> receiverIds,
            @Param("types") List<NotificationType> types);

    @Query("""
    SELECT n
    FROM NotificationEntity n
    WHERE n.authorId = :authorId
    """)
    List<NotificationEntity> findAllByAuthorId(@Param("authorId") UUID authorId);

    @Query("""
    SELECT n
    FROM NotificationEntity n
    WHERE (
        (n.authorId = :firstUserId AND n.userId = :secondUserId)
        OR
        (n.authorId = :secondUserId AND n.userId = :firstUserId)
    )
    AND n.notificationType = :type
    ORDER BY n.createdAt DESC
    """)
    List<NotificationEntity> findByUserPairAndType(
            @Param("firstUserId") UUID firstUserId,
            @Param("secondUserId") UUID secondUserId,
            @Param("type") NotificationType type);

    @Query("""
    SELECT n
    FROM NotificationEntity n
    WHERE n.targetId = :postId
      AND (n.targetId2 = :commentId OR n.targetId3 = :commentId)
      AND n.notificationType IN :types
    """)
    List<NotificationEntity> findAllCommentNotifications(
            @Param("postId") UUID postId,
            @Param("commentId") UUID commentId,
            @Param("types") Collection<NotificationType> types);

    Optional<NotificationEntity> findFirstByAuthorIdAndUserIdAndNotificationTypeOrderByCreatedAtDesc(
            UUID authorId,
            UUID userId,
            NotificationType notificationType);

    List<NotificationEntity> findAllByUserIdInAndTargetIdAndNotificationTypeInAndIsReadFalse(
            Collection<UUID> userIds,
            UUID targetId,
            Collection<NotificationType> types);

    List<NotificationEntity> findAllByAuthorIdAndUserIdAndTargetIdAndTargetId2AndNotificationType(
            UUID authorId,
            UUID userId,
            UUID targetId,
            UUID targetId2,
            NotificationType type);

    Page<NotificationEntity> findAllByUserIdAndIsReadFalse(UUID userId, Pageable pageable);

    List<NotificationEntity> findByUserIdAndIsReadFalse(UUID userId);

    int countByUserIdAndIsReadFalse(UUID userId);
}
