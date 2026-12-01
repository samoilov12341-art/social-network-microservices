package ru.skillbox.socialnetwork.post.repository.outbox;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.skillbox.socialnetwork.common.kafka.enums.CommentEventType;
import ru.skillbox.socialnetwork.post.entity.outbox.OutboxCommentEvent;
import ru.skillbox.socialnetwork.post.entity.outbox.StatusPublished;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OutboxCommentEventRepository extends JpaRepository<OutboxCommentEvent, UUID> {

    Optional<OutboxCommentEvent> findFirstByCommentIdAndStatusAndEventType(
            UUID commentId,
            StatusPublished status,
            CommentEventType eventType);

    List<OutboxCommentEvent> findAllByCommentIdInAndStatus(Collection<UUID> commentIds, StatusPublished status);

    List<OutboxCommentEvent> findTop100ByStatusOrderByCreatedAtAsc(StatusPublished status);

    List<OutboxCommentEvent> findAllByCommentIdIn(Collection<UUID> commentIds);
}
