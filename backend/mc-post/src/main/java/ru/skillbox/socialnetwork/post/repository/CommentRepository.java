package ru.skillbox.socialnetwork.post.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.skillbox.socialnetwork.post.entity.Comment;
import ru.skillbox.socialnetwork.post.model.projection.CommentCountProjection;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CommentRepository extends JpaRepository<Comment, UUID>, JpaSpecificationExecutor<Comment> {

    @Query("""
    SELECT c
    FROM Comment c
    WHERE c.id = :commentId
      AND c.postId = :postId
      AND c.authorId = :authorId
      AND c.isDeleted = false
    """)
    Optional<Comment> findCommentByIdAndPostIdAndAuthorId(
            @Param("postId") UUID postId,
            @Param("commentId") UUID commentId,
            @Param("authorId") UUID authorId);

    @Query("""
    SELECT c
    FROM Comment c
    WHERE c.id = :commentId
      AND c.postId = :postId
      AND c.isDeleted = false
    """)
    Optional<Comment> findByIdAndPostId(
            @Param("postId") UUID postId,
            @Param("commentId") UUID commentId);

    @Query("""
    SELECT COUNT(c)
    FROM Comment c
    WHERE c.postId = :postId
      AND c.isDeleted = false
    """)
    Long commentCount(@Param("postId") UUID postId);

    @Query("""
    SELECT c.authorId
    FROM Comment c
    WHERE c.id = :commentId
      AND c.postId = :postId
      AND c.isDeleted = false
    """)
    Optional<UUID> getAuthorIdByCommentIdAndPostId(
            @Param("commentId") UUID commentId,
            @Param("postId") UUID postId);

    @Query("""
    SELECT c.postId AS targetId,
           COUNT(c) AS count
    FROM Comment c
    WHERE c.postId IN :postIds
      AND c.isDeleted = false
    GROUP BY c.postId
    """)
    List<CommentCountProjection> countCommentsByPostIds(
            @Param("postIds") Collection<UUID> postIds);

    @Query("""
    SELECT c.parentCommentId AS targetId,
           COUNT(c) AS count
    FROM Comment c
    WHERE c.parentCommentId IN :commentIds
      AND c.isDeleted = false
    GROUP BY c.parentCommentId
    """)
    List<CommentCountProjection> countCommentsByCommentIds(
            @Param("commentIds") Collection<UUID> commentIds);


    @Modifying
    @Query("""
    UPDATE Comment c
    SET c.isDeleted = true,
        c.deletedAt = :deletedAt
    WHERE c.postId = :postId
    """)
    void deletedTrueByPostId(
            @Param("postId") UUID postId,
            @Param("deletedAt") LocalDateTime deletedAt);

    List<Comment> findAllByPostIdAndParentCommentIdAndIsDeletedFalse(UUID postId, UUID parentCommentId);

    Page<Comment> findAllByPostIdAndParentCommentIdAndIsDeletedFalse(UUID postId, UUID parentCommentId, Pageable pageable);

    boolean existsByIdAndPostIdAndIsDeletedFalse(UUID commentId, UUID postId);

    boolean existsByPostIdAndIsDeletedFalse(UUID postId);

    List<Comment> findAllByPostId(UUID postId);
}
