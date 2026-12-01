package ru.skillbox.socialnetwork.post.repository.outbox;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.skillbox.socialnetwork.common.kafka.enums.PostEventType;
import ru.skillbox.socialnetwork.post.entity.outbox.OutboxPostEvent;
import ru.skillbox.socialnetwork.post.entity.outbox.StatusPublished;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OutboxPostEventRepository extends JpaRepository<OutboxPostEvent, UUID>{

    Optional<OutboxPostEvent> findFirstByPostIdAndStatusAndEventType(
            UUID postId,
            StatusPublished status,
            PostEventType eventType);

    List<OutboxPostEvent> findAllByPostIdAndStatusAndEventTypeIn(
            UUID postId,
            StatusPublished status,
            Collection<PostEventType> eventTypes);

    List<OutboxPostEvent> findAllByPostIdOrderByCreatedAtAsc(UUID postId);

    List<OutboxPostEvent> findTop100ByStatusAndAvailableAtLessThanEqualOrderByAvailableAtAsc(
            StatusPublished status,
            LocalDateTime now);

    List<OutboxPostEvent> findAllByPostId(UUID postId);

    List<OutboxPostEvent> findAllByPostIdAndStatus(
            UUID postId,
            StatusPublished status
    );
}