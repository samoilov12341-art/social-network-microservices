package ru.skillbox.socialnetwork.post.publisher;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import ru.skillbox.socialnetwork.common.kafka.CommentEvent;
import ru.skillbox.socialnetwork.common.kafka.PostEvent;
import ru.skillbox.socialnetwork.common.kafka.enums.CommentEventType;
import ru.skillbox.socialnetwork.common.kafka.enums.PostEventType;
import ru.skillbox.socialnetwork.common.kafka.enums.ReactionTargetType;
import ru.skillbox.socialnetwork.post.entity.Comment;
import ru.skillbox.socialnetwork.post.entity.Post;
import ru.skillbox.socialnetwork.post.entity.outbox.*;
import ru.skillbox.socialnetwork.post.kafka.producer.NotificationProducerService;
import ru.skillbox.socialnetwork.post.repository.CommentRepository;
import ru.skillbox.socialnetwork.post.repository.PostRepository;
import ru.skillbox.socialnetwork.post.repository.outbox.OutboxCommentEventRepository;
import ru.skillbox.socialnetwork.post.repository.outbox.OutboxPostEventRepository;
import ru.skillbox.socialnetwork.post.repository.outbox.OutboxReactionEventRepository;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class OutboxPublisher {

    private final OutboxPostEventRepository outboxPostRepository;
    private final PostRepository postRepository;

    private final OutboxCommentEventRepository outboxCommentRepository;
    private final CommentRepository commentRepository;

    private final OutboxReactionEventRepository outboxReactionRepository;

    private final NotificationProducerService producerService;

    @Scheduled(fixedDelay = 1000)
    public void publishPostEvents() {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        List<OutboxPostEvent> events = outboxPostRepository
                .findTop100ByStatusAndAvailableAtLessThanEqualOrderByAvailableAtAsc(
                                StatusPublished.PENDING,
                                now);

        for (OutboxPostEvent outbox : events) {
            try {
                PostEventType type = outbox.getEventType();
                if (type != PostEventType.POST_CREATE
                        && type != PostEventType.POST_UPDATE
                        && type != PostEventType.POST_DELETE) {
                    outbox.setStatus(StatusPublished.CANCELLED);
                    outboxPostRepository.save(outbox);
                    log.error("Unsupported event type in outbox_post: id={}, type={}", outbox.getId(), type);
                    continue;
                }

                Post post = postRepository.findById(outbox.getPostId()).orElse(null);

                if (post == null) {
                    outbox.setStatus(StatusPublished.CANCELLED);
                    outboxPostRepository.save(outbox);
                    continue;
                }
                if (Boolean.TRUE.equals(post.getIsDeleted()) && outbox.getEventType() != PostEventType.POST_DELETE) {
                    outbox.setStatus(StatusPublished.CANCELLED);
                    outboxPostRepository.save(outbox);
                    continue;
                }

                List<UUID> receiverIds = Optional.ofNullable(outbox.getReceiverIds()).orElseGet(List::of);
                String postText = null;
                LocalDateTime createdAt = null;
                LocalDateTime updatedAt = null;
                List<UUID> receivers = null;

                switch (outbox.getEventType()) {
                    case POST_CREATE -> {
                        postText = post.getTitle();
                        createdAt = post.getCreatedAt();
                        receivers = receiverIds;
                    }
                    case POST_UPDATE -> {
                        updatedAt = post.getUpdateAt();
                    }
                    case POST_DELETE -> {
                        receivers = receiverIds;
                    }
                }

                PostEvent event = new PostEvent(
                        outbox.getId(),
                        post.getAuthorId(),
                        null,
                        post.getId(),
                        post.getAuthorId(),
                        postText,
                        createdAt,
                        updatedAt,
                        outbox.getEventType(),
                        receivers);
                producerService.sendPostEvent(event);

                outbox.setStatus(StatusPublished.PUBLISHED);
                outboxPostRepository.save(outbox);
            } catch (Exception e) {
                if (Thread.currentThread().isInterrupted()) {
                    break;
                }
                outbox.setAttempts(incrementAttempts(outbox.getAttempts()));
                outboxPostRepository.save(outbox);
                log.error("Failed to publish outbox event id={}", outbox.getId(), e);
            }
        }
    }

    @Scheduled(fixedDelay = 1000)
    public void publishCommentEvents() {
        List<OutboxCommentEvent> events = outboxCommentRepository.findTop100ByStatusOrderByCreatedAtAsc(
                StatusPublished.PENDING);

        for (OutboxCommentEvent outbox : events) {
            try {
                Comment comment = commentRepository.findById(outbox.getCommentId()).orElse(null);

                if (comment == null) {
                    outbox.setStatus(StatusPublished.CANCELLED);
                    outboxCommentRepository.save(outbox);
                    continue;
                }

                CommentEventType type = outbox.getEventType();
                boolean createEvent = type == CommentEventType.POST_COMMENT_CREATED
                        || type == CommentEventType.COMMENT_COMMENT_CREATED;
                boolean updateEvent = type == CommentEventType.COMMENT_UPDATE;
                boolean deleteEvent = type == CommentEventType.COMMENT_POST_DELETE
                        || type == CommentEventType.COMMENT_COMMENT_DELETE;

                if (!createEvent && !updateEvent && !deleteEvent) {
                    throw new IllegalStateException("Unsupported comment event type: " + type);
                }

                if (!deleteEvent && Boolean.TRUE.equals(comment.getIsDeleted())) {
                    outbox.setStatus(StatusPublished.CANCELLED);
                    outboxCommentRepository.save(outbox);
                    continue;
                }

                UUID receiverId = null;
                String commentText = null;
                LocalDateTime createdAt = null;
                LocalDateTime updatedAt = null;
                Integer commentsCountDelete = null;

                if (createEvent) {
                    receiverId = outbox.getReceiverId();
                    commentText = comment.getCommentText();
                    createdAt = comment.getCreatedAt();
                    updatedAt = comment.getUpdateAt();
                }
                if (updateEvent) {
                    commentText = comment.getCommentText();
                    updatedAt = comment.getUpdateAt();
                }
                if (deleteEvent) {
                    commentsCountDelete = outbox.getCommentsCountDelete();
                }

                CommentEvent event = new CommentEvent(
                        outbox.getId(),
                        comment.getAuthorId(),
                        receiverId,
                        comment.getPostId(),
                        outbox.getPostAuthorId(),
                        comment.getId(),
                        comment.getParentCommentId(),
                        commentText,
                        type,
                        createdAt,
                        updatedAt,
                        commentsCountDelete);
                producerService.sendCommentEvent(event);

                outbox.setStatus(StatusPublished.PUBLISHED);
                outboxCommentRepository.save(outbox);
            } catch (Exception e) {
                if (Thread.currentThread().isInterrupted()) {
                    break;
                }
                outbox.setAttempts(incrementAttempts(outbox.getAttempts()));
                outboxCommentRepository.save(outbox);
                log.error("Failed to publish outbox event id={}", outbox.getId(), e);
            }
        }
    }

    @Scheduled(fixedDelay = 1000)
    public void publishReactionEvents() {
        List<OutboxReactionEvent> events = outboxReactionRepository.findTop100ByStatusOrderByCreatedAtAsc(
                StatusPublished.PENDING);

        for (OutboxReactionEvent outbox : events) {
            try {
                ReactionEventType type = outbox.getEventType();
                ReactionTargetType targetType = outbox.getTargetType();
                boolean postReaction = type == ReactionEventType.POST_REACTION
                        || type == ReactionEventType.POST_REACTION_DELETE;

                boolean commentReaction = type == ReactionEventType.COMMENT_LIKE
                        || type == ReactionEventType.COMMENT_LIKE_DELETE;
                if ((!postReaction && !commentReaction)
                        || (postReaction && targetType != ReactionTargetType.POST)
                        || (commentReaction && targetType != ReactionTargetType.COMMENT)) {
                    outbox.setStatus(StatusPublished.CANCELLED);
                    outboxReactionRepository.save(outbox);

                    log.error("Invalid reaction outbox event: id={}, type={}, targetType={}",
                            outbox.getId(),
                            type,
                            targetType);
                    continue;
                }

                switch (outbox.getEventType()) {
                    case POST_REACTION, POST_REACTION_DELETE -> {
                        boolean createEvent = type == ReactionEventType.POST_REACTION;

                        PostEvent event = new PostEvent(
                                outbox.getId(),
                                outbox.getUserId(),
                                outbox.getReceiverId(),
                                outbox.getPostId(),
                                outbox.getPostAuthorId(),
                                null,
                                createEvent ? outbox.getEventCreatedAt() : null,
                                null,
                                createEvent ? PostEventType.POST_REACTION : PostEventType.POST_REACTION_DELETE,
                                null);

                        producerService.sendPostEvent(event);
                    }

                    case COMMENT_LIKE, COMMENT_LIKE_DELETE -> {
                        boolean createEvent = type == ReactionEventType.COMMENT_LIKE;

                        CommentEvent event = new CommentEvent(
                                outbox.getId(),
                                outbox.getUserId(),
                                outbox.getReceiverId(),
                                outbox.getPostId(),
                                outbox.getPostAuthorId(),
                                outbox.getCommentId(),
                                outbox.getParentCommentId(),
                                null,
                                createEvent ? CommentEventType.COMMENT_LIKE : CommentEventType.COMMENT_LIKE_DELETE,
                                createEvent ? outbox.getEventCreatedAt() : null,
                                null,
                                null);

                        producerService.sendCommentEvent(event);
                    }
                }

                outbox.setStatus(StatusPublished.PUBLISHED);
                outboxReactionRepository.save(outbox);

            } catch (Exception e) {
                if (Thread.currentThread().isInterrupted()) {
                    break;
                }
                outbox.setAttempts(incrementAttempts(outbox.getAttempts()));
                outboxReactionRepository.save(outbox);
                log.error("Failed to publish reaction outbox event id={}", outbox.getId(), e);
            }
        }
    }

    private Long incrementAttempts(Long attempts) {
        return attempts == null ? 1L : attempts + 1;
    }
}
