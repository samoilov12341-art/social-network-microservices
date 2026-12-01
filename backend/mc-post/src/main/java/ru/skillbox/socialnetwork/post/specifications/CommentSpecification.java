package ru.skillbox.socialnetwork.post.specifications;

import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;
import ru.skillbox.socialnetwork.common.kafka.enums.ReactionTargetType;
import ru.skillbox.socialnetwork.common.kafka.enums.ReactionType;
import ru.skillbox.socialnetwork.post.entity.Comment;
import ru.skillbox.socialnetwork.post.entity.Post;
import ru.skillbox.socialnetwork.post.entity.Reaction;
import ru.skillbox.socialnetwork.post.model.request.CommentSearchRequest;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class CommentSpecification {

    //Reaction field
    private static final String ID_FIELD = "id";
    private static final String TARGET_ID_FIELD = "targetId";
    private static final String REACTION_TYPE_FIELD = "reactionType";
    private static final String TARGET_TYPE_FIELD = "targetType";
    private static final String USER_ID_FIELD = "userId";
    //Comment field
    private static final String POST_ID_FIELD = "postId";
    private static final String PARENT_COMMENT_ID_FIELD = "parentCommentId";
    private static final String COMMENT_TEXT_FIELD = "commentText";
    private static final String IS_DELETED_FIELD = "isDeleted";
    //Post field
    private static final String IMAGE_PATH_FIELD = "imagePath";

    public static Specification<Comment> hasPostId(UUID postId) {
        return ((root, query, cb) ->
            postId == null ? null : cb.equal(root.get(POST_ID_FIELD), postId)
        );
    }

    public static Specification<Comment> hasParentCommentId(UUID parentCommentId) {
        return ((root, query, cb) ->
                parentCommentId == null ? null : cb.equal(root.get(PARENT_COMMENT_ID_FIELD), parentCommentId)
        );
    }

    public static Specification<Comment> hasCommentText(String commentText) {
        return ((root, query, cb) -> {
            if (commentText == null || commentText.isBlank()) {
                return null;
            }

            return cb.like(cb.lower(root.get(COMMENT_TEXT_FIELD)),
                    "%" + commentText.trim().toLowerCase(Locale.ROOT) + "%");
        });
    }

    public static Specification<Comment> hasDeletedStatus(Boolean isDeleted) {
        return ((root, query, cb) ->
            isDeleted == null ? null : cb.equal(root.get(IS_DELETED_FIELD), isDeleted)
        );
    }

    public static Specification<Comment> hasLikeAmount(Long likeAmount) {
        return (root, query, cb) -> {
            if (likeAmount == null) {
                return null;
            }

            Subquery<Long> subquery = query.subquery(Long.class);
            Root<Reaction> reaction = subquery.from(Reaction.class);

            subquery.select(cb.count(reaction));
            subquery.where(
                    cb.equal(reaction.get(TARGET_ID_FIELD), root.get(ID_FIELD)),
                    cb.equal(reaction.get(REACTION_TYPE_FIELD), ReactionType.LIKE));

            return cb.greaterThanOrEqualTo(subquery, likeAmount);
        };
    }

    public static Specification<Comment> hasCommentCount(Long commentCount) {
        return (root, query, cb) -> {
            if (commentCount == null) {
                return null;
            }

            Subquery<Long> subquery = query.subquery(Long.class);
            Root<Comment> childComment = subquery.from(Comment.class);

            subquery.select(cb.count(childComment));
            subquery.where(
                    cb.equal(childComment.get(PARENT_COMMENT_ID_FIELD), root.get(ID_FIELD)),
                    cb.equal(childComment.get(IS_DELETED_FIELD), false));

            return cb.greaterThanOrEqualTo(subquery, commentCount);
        };
    }

    public static Specification<Comment> hasMyLike(Boolean myLike, UUID currentUserId) {
        return (root, query, cb) -> {
            if (myLike == null) {
                return null;
            }

            Subquery<Integer> subquery = query.subquery(Integer.class);
            Root<Reaction> reaction = subquery.from(Reaction.class);

            subquery.select(cb.literal(1));
            subquery.where(
                    cb.equal(reaction.get(TARGET_ID_FIELD), root.get(ID_FIELD)),
                    cb.equal(reaction.get(TARGET_TYPE_FIELD), ReactionTargetType.COMMENT),
                    cb.equal(reaction.get(REACTION_TYPE_FIELD), ReactionType.LIKE),
                    cb.equal(reaction.get(USER_ID_FIELD), currentUserId));

            return myLike ? cb.exists(subquery) : cb.not(cb.exists(subquery));
        };
    }

    public static Specification<Comment> hasImagePath(String imagePath) {
        return (root, query, cb) -> {
            if (imagePath == null || imagePath.isBlank()) {
                return null;
            }

            Subquery<Integer> subquery = query.subquery(Integer.class);
            Root<Post> post = subquery.from(Post.class);

            subquery.select(cb.literal(1));
            subquery.where(
                    cb.equal(post.get(ID_FIELD), root.get(POST_ID_FIELD)),
                    cb.equal(post.get(IMAGE_PATH_FIELD), imagePath.trim()));

            return cb.exists(subquery);
        };
    }

    public static Specification<Comment> hasCommentType(String commentType) {
        return (root, query, cb) -> {
            if (commentType == null || commentType.isBlank()) {
                return null;
            }

            return switch (commentType.trim().toUpperCase(Locale.ROOT)) {
                case "POST" -> cb.isNull(root.get(PARENT_COMMENT_ID_FIELD));
                case "COMMENT" -> cb.isNotNull(root.get(PARENT_COMMENT_ID_FIELD));
                default -> cb.disjunction();
            };
        };
    }

    public static Specification<Comment> hasNoParentComment() {
        return (root, query, cb) ->
                cb.isNull(root.get(PARENT_COMMENT_ID_FIELD));
    }

    public static Specification<Comment> build(
            CommentSearchRequest request,
            UUID postId,
            UUID currentUserId) {

        List<Specification<Comment>> specifications = new ArrayList<>();

        if (postId != null) {
            specifications.add(hasPostId(postId));
        }
        if (request.getParentCommentId() != null) {
            specifications.add(hasParentCommentId(request.getParentCommentId()));
        }
        if (request.getCommentText() != null) {
            specifications.add(hasCommentText(request.getCommentText()));
        }
        if (request.getIsDeleted() != null) {
            specifications.add(hasDeletedStatus(request.getIsDeleted()));
        } else {
            specifications.add(hasDeletedStatus(false));
        }
        if (request.getLikeAmount() != null) {
            specifications.add(hasLikeAmount(request.getLikeAmount()));
        }
        if (request.getCommentsCount() != null) {
            specifications.add(hasCommentCount(request.getCommentsCount()));
        }
        if (request.getMyLike() != null) {
            specifications.add(hasMyLike(request.getMyLike(), currentUserId));
        }
        if (request.getImagePath() != null) {
            specifications.add(hasImagePath(request.getImagePath()));
        }
        if (request.getCommentType() != null) {
            specifications.add(hasCommentType(request.getCommentType()));
        }

        return specifications.stream()
                .reduce(Specification::and)
                .orElse((root, query, cb) -> cb.conjunction());
    }
}
