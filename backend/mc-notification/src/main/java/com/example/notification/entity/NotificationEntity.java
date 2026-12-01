package com.example.notification.entity;

import jakarta.persistence.*;
import lombok.*;
import ru.skillbox.socialnetwork.common.kafka.enums.NotificationType;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "notification")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationEntity {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "author_id", nullable = false)
    private UUID authorId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "target_id")
    private UUID targetId;

    @Column(name = "target_id2")
    private UUID targetId2;

    @Column(name = "target_id3")
    private UUID targetId3;

    private String content;

    @Enumerated(EnumType.STRING)
    @Column(name = "notification_type")
    private NotificationType notificationType;

    @Column(name = "is_read")
    private Boolean isRead;

    @Column(name = "created_at")
    private LocalDateTime createdAt;
}
