package ru.skillbox.socialnetwork.post.entity.outbox;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;
import ru.skillbox.socialnetwork.common.kafka.enums.CommentEventType;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

@Entity
@Table(name = "outbox_comment")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class OutboxCommentEvent {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @Column(name = "comment_id", nullable = false)
    private UUID commentId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_published", nullable = false)
    private StatusPublished status;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false)
    private CommentEventType eventType;

    @Column(name = "receiver_id")
    private UUID receiverId;

    @Column(name = "post_author_id", nullable = false)
    private UUID postAuthorId;

    @Column(name = "count_delete")
    private Integer commentsCountDelete;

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
