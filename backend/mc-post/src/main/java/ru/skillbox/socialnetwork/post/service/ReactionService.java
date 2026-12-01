package ru.skillbox.socialnetwork.post.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.skillbox.socialnetwork.common.dto.ReactionDto;
import ru.skillbox.socialnetwork.common.dto.ReactionInfo;
import ru.skillbox.socialnetwork.common.dto.RequestReactionDto;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;
import ru.skillbox.socialnetwork.common.kafka.enums.ReactionTargetType;
import ru.skillbox.socialnetwork.common.kafka.enums.ReactionType;
import ru.skillbox.socialnetwork.post.entity.Comment;
import ru.skillbox.socialnetwork.post.entity.Post;
import ru.skillbox.socialnetwork.post.entity.Reaction;
import ru.skillbox.socialnetwork.post.entity.outbox.OutboxReactionEvent;
import ru.skillbox.socialnetwork.post.entity.outbox.ReactionEventType;
import ru.skillbox.socialnetwork.post.entity.outbox.StatusPublished;
import ru.skillbox.socialnetwork.post.exception.NotFound;
import ru.skillbox.socialnetwork.post.mapper.ReactionMapper;
import ru.skillbox.socialnetwork.post.model.dto.ReactionEntityInfo;
import ru.skillbox.socialnetwork.post.repository.CommentRepository;
import ru.skillbox.socialnetwork.post.repository.PostRepository;
import ru.skillbox.socialnetwork.post.repository.ReactionRepository;
import ru.skillbox.socialnetwork.post.repository.outbox.OutboxReactionEventRepository;
import ru.skillbox.socialnetwork.post.security.SecurityUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ReactionService {

    private final ReactionRepository reactionRepository;
    private final CommentRepository commentRepository;
    private final PostRepository postRepository;
    private final OutboxReactionEventRepository outboxReactionRepository;
    private final ReactionMapper reactionMapper;

    @Transactional
    public ReactionDto createReactionInPost(UUID postId, RequestReactionDto request) {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new NotFound(CodeError.POST_NOT_FOUND));

        if (Boolean.TRUE.equals(post.getIsDeleted())) {
            throw new NotFound(CodeError.POST_NOT_FOUND);
        }

        Reaction reaction = reactionRepository.findByUserIdAndTargetTypeAndTargetId(
                currentUserId,
                ReactionTargetType.POST,
                postId)
                .orElseGet(Reaction::new);

        reaction.setUserId(currentUserId);
        reaction.setTargetId(post.getId());
        reaction.setTargetType(ReactionTargetType.POST);
        reaction.setReactionType(parseReactionType(request.getReactionType()));
        Reaction save = reactionRepository.save(reaction);

        saveReactionOutbox(save,
                ReactionTargetType.POST,
                post.getId(),
                null,
                post.getAuthorId(),
                post.getAuthorId(),
                null,
                ReactionEventType.POST_REACTION,
                save.getCreatedAt());

        return reactionMapper.toDto(createReactionInfo(save));
    }

    @Transactional
    public void createdReactionInComment(UUID postId, UUID commentId) {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new NotFound(CodeError.POST_NOT_FOUND));

        if (Boolean.TRUE.equals(post.getIsDeleted())) {
            throw new NotFound(CodeError.POST_NOT_FOUND);
        }

        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new NotFound(CodeError.COMMENT_NOT_FOUND));

        if (!comment.getPostId().equals(postId)
                || Boolean.TRUE.equals(comment.getIsDeleted())) {
            throw new NotFound(CodeError.COMMENT_NOT_FOUND);
        }

        Reaction reaction = reactionRepository.findByUserIdAndTargetTypeAndTargetId(
                currentUserId,
                ReactionTargetType.COMMENT,
                comment.getId())
                .orElseGet(Reaction::new);

        reaction.setTargetId(comment.getId());
        reaction.setReactionType(ReactionType.LIKE);
        reaction.setUserId(currentUserId);
        reaction.setTargetType(ReactionTargetType.COMMENT);

        Reaction save = reactionRepository.save(reaction);

        saveReactionOutbox(save,
                ReactionTargetType.COMMENT,
                comment.getPostId(),
                comment.getId(),
                comment.getAuthorId(),
                post.getAuthorId(),
                comment.getParentCommentId(),
                ReactionEventType.COMMENT_LIKE,
                comment.getCreatedAt());
    }

    @Transactional
    public void deleteReactionFromComment(UUID postId, UUID commentId) {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        Comment comment = commentRepository.findByIdAndPostId(postId, commentId)
                .orElseThrow(() -> new NotFound(CodeError.COMMENT_NOT_FOUND));

        Reaction reaction = reactionRepository.findByUserIdAndTargetTypeAndTargetId(
                currentUserId,
                ReactionTargetType.COMMENT,
                commentId)
                .orElse(null);

        if (reaction == null) {
            return;
        }

        UUID authorPostId = postRepository.getAuthorIdByPostId(postId)
                .orElseThrow(() -> new NotFound(CodeError.POST_NOT_FOUND));

        saveReactionOutbox(reaction,
                ReactionTargetType.COMMENT,
                postId,
                comment.getId(),
                comment.getAuthorId(),
                authorPostId,
                comment.getParentCommentId(),
                ReactionEventType.COMMENT_LIKE_DELETE,
                null);

        reactionRepository.delete(reaction);
    }

    @Transactional
    public void deleteReactionFromPost(UUID postId) {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new NotFound(CodeError.POST_NOT_FOUND));

        Reaction reaction = reactionRepository.findByUserIdAndTargetTypeAndTargetId(
                currentUserId,
                ReactionTargetType.POST,
                postId)
                .orElse(null);

        if (reaction == null) {
            return;
        }

        saveReactionOutbox(reaction,
                ReactionTargetType.POST,
                post.getId(),
                null,
                post.getAuthorId(),
                post.getAuthorId(),
                null,
                ReactionEventType.POST_REACTION_DELETE,
                null);

        reactionRepository.delete(reaction);
    }

    private ReactionEntityInfo createReactionInfo(Reaction reaction) {
        ReactionEntityInfo info = new ReactionEntityInfo();
        info.setActive(true);
        info.setQuantity(reactionRepository.likeCount(
                reaction.getTargetId(),
                reaction.getTargetType(),
                reaction.getReactionType()));
        info.setReaction(String.valueOf(reaction.getReactionType()));

        List<ReactionInfo> reactionsInfo = reactionRepository.findReactionCountFromTarget(
                reaction.getTargetId(),
                reaction.getTargetType())
                .stream()
                .map(projection -> {
                    ReactionInfo reactionInfo = new ReactionInfo();
                    reactionInfo.setReactionType(String.valueOf(projection.getReactionType()));
                    reactionInfo.setCount(projection.getCount());
                    return reactionInfo;
                })
                .toList();

        info.setReactionsInfo(reactionsInfo);

        return info;
    }

    private ReactionType parseReactionType(String value) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Reaction type is required"
            );
        }

        try {
            return ReactionType.valueOf(
                    value.trim().toUpperCase(Locale.ROOT)
            );
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported reaction type: " + value
            );
        }
    }

    private void saveReactionOutbox(
            Reaction reaction,
            ReactionTargetType targetType,
            UUID postId,
            UUID commentId,
            UUID receiverId,
            UUID postAuthorId,
            UUID parentCommentId,
            ReactionEventType eventType,
            LocalDateTime eventCreatedAt
    ) {
        OutboxReactionEvent outboxEvent = new OutboxReactionEvent();
        outboxEvent.setReactionId(reaction.getId());
        outboxEvent.setUserId(reaction.getUserId());
        outboxEvent.setTargetType(targetType);
        outboxEvent.setPostId(postId);
        outboxEvent.setCommentId(commentId);
        outboxEvent.setReceiverId(receiverId);
        outboxEvent.setPostAuthorId(postAuthorId);
        outboxEvent.setParentCommentId(parentCommentId);
        outboxEvent.setEventType(eventType);
        outboxEvent.setEventCreatedAt(eventCreatedAt);
        outboxEvent.setStatus(StatusPublished.PENDING);
        outboxEvent.setAttempts(0L);

        outboxReactionRepository.save(outboxEvent);
    }
}
