package ru.skillbox.socialnetwork.post.entity.outbox;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;
import ru.skillbox.socialnetwork.common.kafka.enums.PostEventType;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "outbox_post")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class OutboxPostEvent {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @Column(name = "post_id", nullable = false)
    private UUID postId;

    @Column(name = "available_at", nullable = false)
    private LocalDateTime availableAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_published", nullable = false)
    private StatusPublished status;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "outbox_post_receivers",
            joinColumns = @JoinColumn(name = "outbox_post_id")
    )
    @OrderColumn(name = "receiver_order")
    @Column(name = "receiver_id", nullable = false)
    private List<UUID> receiverIds = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false)
    private PostEventType eventType;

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
