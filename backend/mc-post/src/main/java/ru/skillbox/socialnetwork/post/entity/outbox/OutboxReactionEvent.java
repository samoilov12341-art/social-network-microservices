package ru.skillbox.socialnetwork.post.entity.outbox;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;
import ru.skillbox.socialnetwork.common.kafka.enums.ReactionTargetType;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

@Entity
@Table(name = "outbox_reaction")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class OutboxReactionEvent {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @Column(name = "reaction_id", nullable = false)
    private UUID reactionId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_published", nullable = false)
    private StatusPublished status;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_type", nullable = false)
    private ReactionTargetType targetType;

    @Column(name = "post_id", nullable = false)
    private UUID postId;

    @Column(name = "comment_id")
    private UUID commentId;

    @Column(name = "receiver_id", nullable = false)
    private UUID receiverId;

    @Column(name = "post_author_id", nullable = false)
    private UUID postAuthorId;

    @Column(name = "parent_comment_id")
    private UUID parentCommentId;

    @Column(name = "event_created_at")
    private LocalDateTime eventCreatedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false)
    private ReactionEventType eventType;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "attempts", nullable = false)
    private Long attempts;

    @PrePersist
    private void prePersist() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now(ZoneOffset.UTC);
        }
        if (attempts == null) {
            attempts = 0L;
        }
    }
}
