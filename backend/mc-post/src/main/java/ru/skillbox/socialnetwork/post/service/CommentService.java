package ru.skillbox.socialnetwork.post.service;

import jakarta.ws.rs.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.skillbox.socialnetwork.common.dto.CommentDto;
import ru.skillbox.socialnetwork.common.dto.PageCommentDto;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;
import ru.skillbox.socialnetwork.common.kafka.enums.CommentEventType;
import ru.skillbox.socialnetwork.common.kafka.enums.ReactionTargetType;
import ru.skillbox.socialnetwork.common.kafka.enums.ReactionType;
import ru.skillbox.socialnetwork.post.entity.Comment;
import ru.skillbox.socialnetwork.post.entity.Post;
import ru.skillbox.socialnetwork.post.entity.outbox.OutboxCommentEvent;
import ru.skillbox.socialnetwork.post.entity.outbox.OutboxReactionEvent;
import ru.skillbox.socialnetwork.post.entity.outbox.StatusPublished;
import ru.skillbox.socialnetwork.post.exception.NotFound;
import ru.skillbox.socialnetwork.post.mapper.CommentMapper;
import ru.skillbox.socialnetwork.post.model.projection.CommentCountProjection;
import ru.skillbox.socialnetwork.post.model.projection.MyReactionProjection;
import ru.skillbox.socialnetwork.post.model.projection.ReactionCountProjection;
import ru.skillbox.socialnetwork.post.model.request.CommentSearchRequest;
import ru.skillbox.socialnetwork.post.model.dto.CommentInfo;
import ru.skillbox.socialnetwork.post.repository.CommentRepository;
import ru.skillbox.socialnetwork.post.repository.PostRepository;
import ru.skillbox.socialnetwork.post.repository.ReactionRepository;
import ru.skillbox.socialnetwork.post.repository.outbox.OutboxCommentEventRepository;
import ru.skillbox.socialnetwork.post.repository.outbox.OutboxReactionEventRepository;
import ru.skillbox.socialnetwork.post.security.SecurityUtils;
import ru.skillbox.socialnetwork.post.specifications.CommentSpecification;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class CommentService {

    private final CommentRepository commentRepository;
    private final PostRepository postRepository;
    private final ReactionRepository reactionRepository;
    private final OutboxCommentEventRepository outboxCommentRepository;
    private final OutboxReactionEventRepository outboxReactionRepository;
    private final CommentMapper commentMapper;

    public PageCommentDto findAllComments(UUID postId, CommentSearchRequest request, Pageable pageable) {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        Specification<Comment> specification = CommentSpecification.build(request, postId, currentUserId)
                .and(CommentSpecification.hasNoParentComment());
        Page<Comment> comments = commentRepository.findAll(specification, pageable);

        return commentMapper.toPageCommentDto(comments, createCommentsInfo(comments.getContent(), postId));
    }

    public PageCommentDto findAllSubcomments(UUID postId, UUID commentId, Pageable pageable) {
        if (!commentRepository.existsByIdAndPostIdAndIsDeletedFalse(commentId, postId)) {
            throw new NotFoundException("Comment not found");
        }
        Page<Comment> comments = commentRepository.findAllByPostIdAndParentCommentIdAndIsDeletedFalse(
                postId,
                commentId,
                pageable);

        return commentMapper.toPageCommentDto(comments, createCommentsInfo(comments.getContent(), postId));
    }

    @Transactional
    public void createComment(UUID postId, CommentDto request) {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        Comment saveEntity = commentRepository.save(commentMapper.toEntity(request, postId, currentUserId));

        boolean isReply = saveEntity.getParentCommentId() != null;

        CommentEventType type = isReply
                ? CommentEventType.COMMENT_COMMENT_CREATED
                : CommentEventType.POST_COMMENT_CREATED;

        UUID receiverId;
        if (!isReply) {
            receiverId = postRepository.getAuthorIdByPostId(postId)
                    .orElseThrow(() -> new NotFound(CodeError.POST_NOT_FOUND));
        } else {
            UUID replyTargetId = request.getReplyToCommentId() != null
                    ? request.getReplyToCommentId()
                    : saveEntity.getParentCommentId();

            receiverId = commentRepository.getAuthorIdByCommentIdAndPostId(replyTargetId, postId)
                    .orElseThrow(() -> new NotFound(CodeError.RECIPIENT_NOT_FOUND));
        }

        UUID postAuthorId = postRepository
                .getAuthorIdByPostId(postId)
                .orElseThrow(() -> new NotFound(CodeError.POST_NOT_FOUND));

        OutboxCommentEvent outboxEvent = new OutboxCommentEvent();
        outboxEvent.setCommentId(saveEntity.getId());
        outboxEvent.setStatus(StatusPublished.PENDING);
        outboxEvent.setAttempts(0L);
        outboxEvent.setEventType(type);
        outboxEvent.setReceiverId(receiverId);
        outboxEvent.setPostAuthorId(postAuthorId);

        outboxCommentRepository.save(outboxEvent);
    }

    @Transactional
    public void updateComment(UUID postId, UUID commentId, CommentDto request) {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        Comment comment = commentRepository.findCommentByIdAndPostIdAndAuthorId(
                postId,
                commentId,
                currentUserId)
                .orElseThrow(() -> new NotFound(CodeError.COMMENT_NOT_FOUND));

        if (Boolean.TRUE.equals(comment.getIsDeleted())) {
            throw new NotFound(CodeError.COMMENT_NOT_FOUND);
        }

        comment.setCommentText(request.getCommentText());
        comment.setUpdateAt(LocalDateTime.now(ZoneOffset.UTC));

        CommentEventType type = comment.getParentCommentId() != null
                ? CommentEventType.COMMENT_COMMENT_CREATED
                : CommentEventType.POST_COMMENT_CREATED;

        Optional<OutboxCommentEvent> pendingCreate = outboxCommentRepository.findFirstByCommentIdAndStatusAndEventType(
                commentId,
                StatusPublished.PENDING,
                type);

        if (pendingCreate.isPresent()) {
            return;
        }

        Optional<OutboxCommentEvent> pendingUpdate = outboxCommentRepository.findFirstByCommentIdAndStatusAndEventType(
                commentId,
                StatusPublished.PENDING,
                CommentEventType.COMMENT_UPDATE);

        if (pendingUpdate.isPresent()) {
            return;
        }

        UUID postAuthorId = postRepository.getAuthorIdByPostId(postId)
                .orElseThrow(() -> new NotFound(CodeError.POST_NOT_FOUND));

        OutboxCommentEvent outboxEvent = new OutboxCommentEvent();
        outboxEvent.setCommentId(comment.getId());
        outboxEvent.setStatus(StatusPublished.PENDING);
        outboxEvent.setAttempts(0L);
        outboxEvent.setEventType(CommentEventType.COMMENT_UPDATE);
        outboxEvent.setPostAuthorId(postAuthorId);

        outboxCommentRepository.save(outboxEvent);
    }

    @Transactional
    public void deleteComment(UUID postId, UUID commentId) {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        LocalDateTime deleteTime = LocalDateTime.now(ZoneOffset.UTC);

        Comment comment = commentRepository.findCommentByIdAndPostIdAndAuthorId(
                postId,
                commentId,
                currentUserId)
                .orElseThrow(() -> new NotFound(CodeError.COMMENT_NOT_FOUND));

        if (Boolean.TRUE.equals(comment.getIsDeleted())) {
            return;
        }

        List<Comment> comments = commentRepository.findAllByPostIdAndParentCommentIdAndIsDeletedFalse(
                postId,
                commentId);

        List<UUID> affectedCommentIds = Stream.concat(
                Stream.of(commentId),
                comments.stream().map(Comment::getId))
                .distinct()
                .toList();
        List<OutboxCommentEvent> commentHistory = outboxCommentRepository.findAllByCommentIdIn(affectedCommentIds);
        List<OutboxReactionEvent> reactionHistory = outboxReactionRepository.findAllByCommentIdIn(affectedCommentIds);

        CommentEventType type = comment.getParentCommentId() != null
                ? CommentEventType.COMMENT_COMMENT_DELETE
                : CommentEventType.COMMENT_POST_DELETE;

        UUID postAuthorId = postRepository.getAuthorIdByPostId(postId)
                .orElseThrow(() -> new NotFound(CodeError.POST_NOT_FOUND));

        comment.setIsDeleted(true);
        comment.setDeletedAt(deleteTime);

        comments.forEach(subcomment -> {
            subcomment.setIsDeleted(true);
            subcomment.setDeletedAt(deleteTime);
        });

        reactionRepository.deleteTrueByTargetIdsAndTargetType(
                affectedCommentIds,
                ReactionTargetType.COMMENT,
                deleteTime);

        List<OutboxCommentEvent> pendingCommentEvents = commentHistory.stream()
                .filter(event -> event.getStatus() == StatusPublished.PENDING)
                .toList();
        pendingCommentEvents.forEach(event -> event.setStatus(StatusPublished.CANCELLED));
        outboxCommentRepository.saveAll(pendingCommentEvents);

        List<OutboxReactionEvent> pendingReactionEvents = reactionHistory.stream()
                .filter(event -> event.getStatus() == StatusPublished.PENDING)
                .toList();
        pendingReactionEvents.forEach(event -> event.setStatus(StatusPublished.CANCELLED));
        outboxReactionRepository.saveAll(pendingReactionEvents);

        OutboxCommentEvent outboxEvent = new OutboxCommentEvent();
        outboxEvent.setCommentId(comment.getId());
        outboxEvent.setStatus(StatusPublished.PENDING);
        outboxEvent.setAttempts(0L);
        outboxEvent.setEventType(type);
        outboxEvent.setPostAuthorId(postAuthorId);
        outboxEvent.setCommentsCountDelete(comments.size());

        outboxCommentRepository.save(outboxEvent);
    }

    private Map<UUID, CommentInfo> createCommentsInfo(List<Comment> comments, UUID postId) {
        if (comments.isEmpty()) {
            return Collections.emptyMap();
        }

        List<UUID> commentIds = comments.stream()
                .map(Comment::getId)
                .toList();
        UUID currentUserId = SecurityUtils.getCurrentUserId();

        List<CommentCountProjection> countProjections = commentRepository.countCommentsByCommentIds(commentIds);
        Map<UUID, Long> commentsByComments = countProjections
                .stream()
                .collect(Collectors.toMap(CommentCountProjection::getTargetId, CommentCountProjection::getCount));

        List<ReactionCountProjection> reactionCounts = reactionRepository.findReactionCounts(
                commentIds, ReactionTargetType.COMMENT);
        Map<UUID, List<ReactionCountProjection>> countsByComments = reactionCounts
                .stream()
                .collect(Collectors.groupingBy(ReactionCountProjection::getTargetId));

        List<MyReactionProjection> myReactions = reactionRepository.findMyReactions(
                currentUserId, ReactionTargetType.COMMENT, commentIds);
        Map<UUID, MyReactionProjection> myReactionByComment = myReactions.stream()
                .collect(Collectors.toMap(
                        MyReactionProjection::getTargetId,
                        Function.identity()));

        String imagePath = postRepository.findById(postId)
                .map(Post::getImagePath)
                .filter(path -> !path.isBlank())
                .orElse("");

        Map<UUID, CommentInfo> result = new HashMap<>();

        for (UUID commentId : commentIds) {
            List<ReactionCountProjection> counts = countsByComments.getOrDefault(commentId, Collections.emptyList());
            Long likeCount = counts.stream()
                    .filter(r -> r.getReactionType() == ReactionType.LIKE)
                    .mapToLong(ReactionCountProjection::getCount)
                    .sum();
            MyReactionProjection myReaction = myReactionByComment.get(commentId);

            CommentInfo commentInfo = new CommentInfo();
            commentInfo.setCommentsCount(commentsByComments.getOrDefault(commentId, 0L));
            commentInfo.setLikeAmount(likeCount);
            commentInfo.setMyLike(myReaction != null && myReaction.getReactionType() == ReactionType.LIKE);
            commentInfo.setImagePath(imagePath);

            result.put(commentId, commentInfo);
        }

        return result;
    }
}
