package ru.skillbox.socialnetwork.post.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.skillbox.socialnetwork.common.dto.*;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;
import ru.skillbox.socialnetwork.common.kafka.enums.PostEventType;
import ru.skillbox.socialnetwork.common.kafka.enums.ReactionTargetType;
import ru.skillbox.socialnetwork.common.kafka.enums.ReactionType;
import ru.skillbox.socialnetwork.post.client.FriendFeignClient;
import ru.skillbox.socialnetwork.post.entity.Comment;
import ru.skillbox.socialnetwork.post.entity.Post;
import ru.skillbox.socialnetwork.post.entity.outbox.OutboxCommentEvent;
import ru.skillbox.socialnetwork.post.entity.outbox.OutboxPostEvent;
import ru.skillbox.socialnetwork.post.entity.outbox.OutboxReactionEvent;
import ru.skillbox.socialnetwork.post.entity.outbox.StatusPublished;
import ru.skillbox.socialnetwork.post.exception.Conflict;
import ru.skillbox.socialnetwork.post.exception.NotFound;
import ru.skillbox.socialnetwork.post.mapper.PostMapper;
import ru.skillbox.socialnetwork.post.model.projection.CommentCountProjection;
import ru.skillbox.socialnetwork.post.model.projection.MyReactionProjection;
import ru.skillbox.socialnetwork.post.model.request.PostsSearchRequest;
import ru.skillbox.socialnetwork.post.model.projection.ReactionCountProjection;
import ru.skillbox.socialnetwork.post.model.dto.PostInfo;
import ru.skillbox.socialnetwork.post.repository.CommentRepository;
import ru.skillbox.socialnetwork.post.repository.PostRepository;
import ru.skillbox.socialnetwork.post.repository.ReactionRepository;
import ru.skillbox.socialnetwork.post.repository.outbox.OutboxCommentEventRepository;
import ru.skillbox.socialnetwork.post.repository.outbox.OutboxPostEventRepository;
import ru.skillbox.socialnetwork.post.repository.outbox.OutboxReactionEventRepository;
import ru.skillbox.socialnetwork.post.security.SecurityUtils;
import ru.skillbox.socialnetwork.post.specifications.PostSpecifications;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PostService {

    private final PostRepository postRepository;
    private final ReactionRepository reactionRepository;
    private final CommentRepository commentRepository;
    private final OutboxPostEventRepository outboxPostRepository;
    private final OutboxCommentEventRepository outboxCommentRepository;
    private final OutboxReactionEventRepository outboxReactionRepository;
    private final PostMapper postMapper;
    private final FriendFeignClient friendFeignClient;

    @Transactional(readOnly = true)
    public PostDto getPost(UUID postId) {
        Post entity = postRepository.findById(postId)
                .orElseThrow(() -> new NotFound(CodeError.POST_NOT_FOUND));
        PostInfo info = createPostInfo(postId);

        return postMapper.toDto(entity, info);
    }

    @Transactional(readOnly = true)
    public PagePostDto findAllPosts(PostsSearchRequest request, Pageable pageable) {
        boolean withFriends = Boolean.TRUE.equals(request.getWithFriends());

        List<UUID> accountIds = new ArrayList<>();

        if (withFriends) {
            accountIds.addAll(friendFeignClient.getFriends());
        }

        UUID currentUserId = SecurityUtils.getCurrentUserId();
        accountIds.add(currentUserId);

        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        Specification<Post> specification = PostSpecifications.build(request, accountIds)
                .and(PostSpecifications.visibleByPublishDate(currentUserId, now));
        Page<Post> posts = postRepository.findAll(specification, pageable);

        return postMapper.toPagePostDto(posts, createPostInfo(posts.getContent()));
    }

    @Transactional(readOnly = true)
    public List<TagDto> findTagByName(String name) {
        if (name == null || name.isBlank()) {
            return List.of();
        }

        List<String> tagNames = postRepository.searchTagNames(
                name.trim(),
                PageRequest.of(0, 5));

        return tagNames
                .stream()
                .map(tagName -> {
                    TagDto dto = new TagDto();
                    dto.setName(tagName);
                    return dto;
                })
                .toList();
    }

    @Transactional
    public void createPost(PostDto request) {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        Post saveEntity = postRepository.save(postMapper.toEntity(request, currentUserId));
        List<UUID> receiverIds = Optional
                .ofNullable(friendFeignClient.findFriendsIds(saveEntity.getAuthorId()))
                .orElseGet(List::of)
                .stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        OutboxPostEvent outboxEvent = new OutboxPostEvent();
        outboxEvent.setPostId(saveEntity.getId());
        outboxEvent.setAvailableAt(resolveAvailableAt(saveEntity.getPublishDate()));
        outboxEvent.setStatus(StatusPublished.PENDING);
        outboxEvent.setAttempts(0L);
        outboxEvent.setEventType(PostEventType.POST_CREATE);
        outboxEvent.setReceiverIds(new ArrayList<>(receiverIds));

        outboxPostRepository.save(outboxEvent);

    }

    @Transactional
    public void updatePost(PostDto request) {
        if (request.getId() == null) {
            throw new NotFound(CodeError.POST_NOT_FOUND);
        }

        Post post = postRepository.findById(request.getId())
                .orElseThrow(() -> new NotFound(CodeError.POST_NOT_FOUND));

        if (checkPostUpdated(post.getId())) {
            throw new Conflict(CodeError.POST_EDIT_FORBIDDEN);
        }

        LocalDateTime dateTime = LocalDateTime.now(ZoneOffset.UTC);
        post.setUpdateAt(dateTime);
        post.setImagePath(request.getImagePath());
        post.setPostText(request.getPostText());
        post.setTitle(request.getTitle());
        post.setPublishDate(request.getPublishDate() == null
                ? null
                : request.getPublishDate().withOffsetSameInstant(ZoneOffset.UTC).toLocalDateTime());

        if (request.getTags() != null) {
            post.setTags(postMapper.tagsToStrings(request.getTags()));
        }

        LocalDateTime availableAt = resolveAvailableAt(post.getPublishDate());
        Optional<OutboxPostEvent> pendingCreate = outboxPostRepository.findFirstByPostIdAndStatusAndEventType(
                post.getId(),
                StatusPublished.PENDING,
                PostEventType.POST_CREATE);

        if (pendingCreate.isPresent()) {
            OutboxPostEvent outboxEvent = pendingCreate.get();
            outboxEvent.setAvailableAt(resolveAvailableAt(post.getPublishDate()));
            return;
        }

        Optional<OutboxPostEvent> pendingUpdate = outboxPostRepository.findFirstByPostIdAndStatusAndEventType(
                post.getId(),
                StatusPublished.PENDING,
                PostEventType.POST_UPDATE);

        if (pendingUpdate.isPresent()) {
            OutboxPostEvent outboxEvent = pendingUpdate.get();
            outboxEvent.setAvailableAt(availableAt);
            return;
        }

        OutboxPostEvent outboxEvent = new OutboxPostEvent();
        outboxEvent.setPostId(post.getId());
        outboxEvent.setAvailableAt(availableAt);
        outboxEvent.setStatus(StatusPublished.PENDING);
        outboxEvent.setAttempts(0L);
        outboxEvent.setEventType(PostEventType.POST_UPDATE);
        outboxEvent.setReceiverIds(new ArrayList<>());

        outboxPostRepository.save(outboxEvent);

    }

    @Transactional
    public void deletePost(UUID postId) {
        LocalDateTime dateTime = LocalDateTime.now(ZoneOffset.UTC);

        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new NotFound(CodeError.POST_NOT_FOUND));

        if (Boolean.TRUE.equals(post.getIsDeleted())) {
            return;
        }

        List<OutboxPostEvent> postHistory = outboxPostRepository.findAllByPostId(postId);
        List<Comment> comments = commentRepository.findAllByPostId(postId);

        List<UUID> commentIds = comments.stream()
                .map(Comment::getId)
                .distinct()
                .toList();

        List<OutboxCommentEvent> commentHistory = commentIds.isEmpty()
                ? List.of()
                : outboxCommentRepository.findAllByCommentIdIn(commentIds);

        List<OutboxReactionEvent> reactionHistory =
                outboxReactionRepository.findAllByPostId(postId);

        Set<UUID> receiverIds = new LinkedHashSet<>();

        postHistory.stream()
                .filter(event -> event.getStatus() != StatusPublished.CANCELLED)
                .map(OutboxPostEvent::getReceiverIds)
                .filter(Objects::nonNull)
                .flatMap(Collection::stream)
                .filter(Objects::nonNull)
                .forEach(receiverIds::add);

        commentHistory.stream()
                .filter(event -> event.getStatus() != StatusPublished.CANCELLED)
                .map(OutboxCommentEvent::getReceiverId)
                .filter(Objects::nonNull)
                .forEach(receiverIds::add);

        reactionHistory.stream()
                .filter(event -> event.getStatus() != StatusPublished.CANCELLED)
                .map(OutboxReactionEvent::getReceiverId)
                .filter(Objects::nonNull)
                .forEach(receiverIds::add);

        List<OutboxPostEvent> pendingPostEvents = postHistory.stream()
                .filter(event -> event.getStatus() == StatusPublished.PENDING)
                .toList();
        pendingPostEvents.forEach(event -> event.setStatus(StatusPublished.CANCELLED));
        outboxPostRepository.saveAll(pendingPostEvents);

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

        commentRepository.deletedTrueByPostId(postId, dateTime);
        reactionRepository.deleteTrueAllForPostAndComments(postId, dateTime);

        post.setIsDeleted(true);
        post.setDeletedAt(dateTime);

        OutboxPostEvent outboxEvent = new OutboxPostEvent();
        outboxEvent.setPostId(post.getId());
        outboxEvent.setAvailableAt(dateTime);
        outboxEvent.setStatus(StatusPublished.PENDING);
        outboxEvent.setAttempts(0L);
        outboxEvent.setEventType(PostEventType.POST_DELETE);
        outboxEvent.setReceiverIds(new ArrayList<>(receiverIds));

        outboxPostRepository.save(outboxEvent);
    }

    @Transactional
    public void deleteAllPost(UUID authorId) {
        List<Post> posts = postRepository.findAllByAuthorId(authorId);
        if (!posts.isEmpty()) {
            for (Post post : posts) {
                post.setIsDeleted(true);
            }
        }
    }

    private Map<UUID, PostInfo> createPostInfo(List<Post> posts) {
        if (posts.isEmpty()) {
            return Collections.emptyMap();
        }

        List<UUID> postIds = posts.stream()
                .map(Post::getId)
                .toList();
        UUID currentUserId = SecurityUtils.getCurrentUserId();

        List<ReactionCountProjection> reactionCounts = reactionRepository.findReactionCounts(
                postIds, ReactionTargetType.POST);

        List<MyReactionProjection> myReactions = reactionRepository.findMyReactions(
                currentUserId, ReactionTargetType.POST, postIds);

        List<CommentCountProjection> commentCounts = commentRepository.countCommentsByPostIds(postIds);

        Map<UUID, List<ReactionCountProjection>> countsByPost = reactionCounts.stream()
                        .collect(Collectors.groupingBy(
                                ReactionCountProjection::getTargetId));

        Map<UUID, MyReactionProjection> myReactionByPost = myReactions.stream()
                        .collect(Collectors.toMap(
                                MyReactionProjection::getTargetId,
                                Function.identity()));

        Map<UUID, Long> commentsByPost = commentCounts.stream()
                        .collect(Collectors.toMap(
                                CommentCountProjection::getTargetId,
                                CommentCountProjection::getCount));

        Map<UUID, PostInfo> result = new HashMap<>();

        for (UUID postId : postIds) {
            List<ReactionCountProjection> counts =
                    countsByPost.getOrDefault(postId, Collections.emptyList());

            MyReactionProjection myReaction = myReactionByPost.get(postId);

            PostInfo info = new PostInfo();

            Long likeCount = counts.stream()
                    .filter(r -> r.getReactionType() == ReactionType.LIKE)
                    .mapToLong(ReactionCountProjection::getCount)
                    .sum();

            info.setLikeCount(likeCount);
            info.setCommentsCount(commentsByPost.getOrDefault(postId, 0L));
            info.setMyLike(myReaction != null
                    && myReaction.getReactionType() == ReactionType.LIKE);

            info.setMyReactionType(myReaction == null
                    ? null
                    : myReaction.getReactionType());

            info.setIsBlocked(false);

            List<ReactionInfo> reactionsInfo = counts.stream()
                    .map(r -> {
                        ReactionInfo dto = new ReactionInfo();
                        dto.setReactionType(r.getReactionType().name());
                        dto.setCount(r.getCount());
                        return dto;
                    })
                    .toList();

            info.setReactionsInfo(reactionsInfo);

            result.put(postId, info);
        }

        return result;
    }

    private PostInfo createPostInfo(UUID postId) {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        Optional<ReactionType> reactionType = reactionRepository.myReaction(
                postId,
                currentUserId,
                ReactionTargetType.POST);

        List<ReactionInfo> reactionInfo = reactionRepository.findReactionCountFromTarget(
                postId, ReactionTargetType.POST)
                .stream()
                .map(projection -> {
                    ReactionInfo info = new ReactionInfo();
                    info.setReactionType(projection.getReactionType().name());
                    info.setCount(projection.getCount());
                    return info;
                })
                .toList();

        PostInfo info = new PostInfo();
        info.setMyLike(reactionType.isPresent());
        info.setLikeCount(reactionRepository.likeCount(postId, ReactionTargetType.POST, ReactionType.LIKE));
        info.setMyReactionType(reactionType.orElse(null));
        info.setIsBlocked(false);
        info.setCommentsCount(commentRepository.commentCount(postId));
        info.setReactionsInfo(reactionInfo);

        return info;
    }

    private boolean checkPostUpdated(UUID postId) {
        boolean hasComment = commentRepository.existsByPostIdAndIsDeletedFalse(postId);
        boolean hasReaction = reactionRepository.existsByTargetIdAndTargetTypeAndIsDeletedFalse(
                postId,
                ReactionTargetType.POST);

        return hasComment || hasReaction;
    }

    private LocalDateTime resolveAvailableAt(LocalDateTime publishDate) {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);

        return publishDate != null && publishDate.isAfter(now)
                ? publishDate
                : now;
    }
}
