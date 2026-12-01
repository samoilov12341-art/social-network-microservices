package ru.skillbox.socialnetwork.post.repository.outbox;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.skillbox.socialnetwork.post.entity.outbox.OutboxReactionEvent;
import ru.skillbox.socialnetwork.post.entity.outbox.StatusPublished;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface OutboxReactionEventRepository extends JpaRepository<OutboxReactionEvent, UUID> {

    List<OutboxReactionEvent> findTop100ByStatusOrderByCreatedAtAsc(StatusPublished status);

    List<OutboxReactionEvent> findAllByPostId(UUID postId);

    List<OutboxReactionEvent> findAllByCommentIdIn(Collection<UUID> commentIds);

    List<OutboxReactionEvent> findAllByPostIdAndStatus(UUID postId, StatusPublished status);

    List<OutboxReactionEvent> findAllByCommentIdInAndStatus(Collection<UUID> commentIds, StatusPublished status);
}
