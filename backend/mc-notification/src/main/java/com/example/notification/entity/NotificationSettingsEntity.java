package com.example.notification.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "notification_settings")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationSettingsEntity {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "user_id", nullable = false, unique = true)
    private UUID userId;

    @Column(name = "friend_request", nullable = false)
    private Boolean friendRequest;

    @Column(name = "friend_birthday", nullable = false)
    private Boolean friendBirthday;

    @Column(name = "post_comment", nullable = false)
    private Boolean postComment;

    @Column(name = "comment_comment", nullable = false)
    private Boolean commentComment;

    @Column(name = "post", nullable = false)
    private Boolean post;

    @Column(name = "message", nullable = false)
    private Boolean message;

    @Column(name = "send_email_message", nullable = false)
    private Boolean sendEmailMessage;

    @PrePersist
    private void prePersist() {
        friendRequest = true;
        friendBirthday = true;
        postComment = true;
        commentComment = true;
        post = true;
        message = true;
        sendEmailMessage = true;
    }
}
