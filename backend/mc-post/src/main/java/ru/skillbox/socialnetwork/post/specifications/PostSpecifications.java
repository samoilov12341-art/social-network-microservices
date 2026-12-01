package ru.skillbox.socialnetwork.post.specifications;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import org.springframework.data.jpa.domain.Specification;
import ru.skillbox.socialnetwork.post.entity.Post;
import ru.skillbox.socialnetwork.post.model.request.PostsSearchRequest;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class PostSpecifications {

    private static final String ID_FIELD = "id";
    private static final String AUTHOR_ID_FIELD = "authorId";
    private static final String TITLE_FIELD = "title";
    private static final String POST_TEXT_FIELD = "postText";
    private static final String IS_DELETED_FIELD = "isDeleted";
    private static final String TAGS_FIELD = "tags";

    public static Specification<Post> hasAuthorId(UUID authorId) {
        return ((root, query, cb) ->
            authorId == null ? null : cb.equal(root.get(AUTHOR_ID_FIELD), authorId)
        );
    }

    public static Specification<Post> hasTitle(String title) {
        return ((root, query, cb) -> {
            if (title == null || title.isBlank()) {
                return null;
            }

            return cb.like(
                    cb.lower(root.get(TITLE_FIELD)),
                    "%" + title.trim().toLowerCase(Locale.ROOT) + "%"
            );
        });
    }

    public static Specification<Post> hasPostText(String postText) {
        return ((root, query, cb) -> {
            if (postText == null || postText.isBlank()) {
                return null;
            }

            return cb.like(cb.lower(root.get(POST_TEXT_FIELD)),
                    "%" + postText.trim().toLowerCase(Locale.ROOT) + "%"
            );
        });
    }

    public static Specification<Post> hasDeletedStatus(Boolean isDeleted) {
        return ((root, query, cb) ->
            isDeleted == null ? null : cb.equal(root.get(IS_DELETED_FIELD), isDeleted)
        );
    }

    public static Specification<Post> hasTagsIn(List<String> tags) {
        return ((root, query, cb) -> {
            if (tags == null || tags.isEmpty()) {
                return null;
            }

            Join<Post, String> tagJoin = root.join(TAGS_FIELD, JoinType.INNER);
            query.distinct(true);

            return tagJoin.in(tags);
        });
    }

    public static Specification<Post> hasIds(List<String> ids) {
        return (root, query, cb) -> {
            if (ids == null || ids.isEmpty()) {
                return null;
            }

            List<UUID> postIds = ids.stream()
                    .map(UUID::fromString)
                    .toList();

            return root.get(ID_FIELD).in(postIds);
        };
    }

    public static Specification<Post> hasAccountIds(List<String> accountIds) {
        return (root, query, cb) -> {
            if (accountIds == null || accountIds.isEmpty()) {
                return null;
            }

            List<UUID> authorIds = accountIds.stream()
                    .map(UUID::fromString)
                    .toList();

            return root.get(AUTHOR_ID_FIELD).in(authorIds);
        };
    }

    public static Specification<Post> excludeAuthors(List<String> blockedIds) {
        return (root, query, cb) -> {
            if (blockedIds == null || blockedIds.isEmpty()) {
                return null;
            }

            List<UUID> authorIds = blockedIds.stream()
                    .map(UUID::fromString)
                    .toList();

            return cb.not(root.get(AUTHOR_ID_FIELD).in(authorIds));
        };
    }

    public static Specification<Post> hasAuthors(List<UUID> authorIds) {
        return (root, query, cb) -> {
            if (authorIds == null || authorIds.isEmpty()) {
                return cb.disjunction();
            }

            return root.get(AUTHOR_ID_FIELD).in(authorIds);
        };
    }

    public static Specification<Post> visibleByPublishDate(UUID currentUserId, LocalDateTime now) {
        return (root, query, cb) -> cb.or(
                cb.isNull(root.get("publishDate")),
                cb.lessThanOrEqualTo(
                        root.get("publishDate"),
                        now
                ),
                cb.equal(root.get("authorId"), currentUserId)
        );
    }

    public static Specification<Post> build(PostsSearchRequest request, List<UUID> authorIds) {
        List<Specification<Post>> specifications = new ArrayList<>();

        if (request.getAuthorId() != null) {
            specifications.add(hasAuthorId(request.getAuthorId()));
        }
        if (request.getTitle() != null && !request.getTitle().isBlank()) {
            specifications.add(hasTitle(request.getTitle()));
        }
        if (request.getPostText() != null && !request.getPostText().isBlank()) {
            specifications.add(hasPostText(request.getPostText()));
        }
        if (request.getIsDeleted() != null) {
            specifications.add(hasDeletedStatus(request.getIsDeleted()));
        } else {
            specifications.add(hasDeletedStatus(false));
        }
        if (request.getTags() != null && !request.getTags().isEmpty()) {
            specifications.add(hasTagsIn(request.getTags()));
        }
        if (request.getIds() != null && !request.getIds().isEmpty()) {
            specifications.add(hasIds(request.getIds()));
        }
        if (request.getAccountIds() != null && !request.getAccountIds().isEmpty()) {
            specifications.add(hasAccountIds(request.getAccountIds()));
        }
        if (Boolean.TRUE.equals(request.getWithFriends())) {
            specifications.add(hasAuthors(authorIds));
        }
        if (request.getWithFriends() != null && request.getWithFriends()) {
            specifications.add(hasAuthors(authorIds));
        }

        return specifications.stream()
                .reduce(Specification::and)
                .orElse((root, query, cb) -> cb.conjunction());
    }

}
