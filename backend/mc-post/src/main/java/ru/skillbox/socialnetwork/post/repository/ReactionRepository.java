package ru.skillbox.socialnetwork.post.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.skillbox.socialnetwork.common.kafka.enums.ReactionTargetType;
import ru.skillbox.socialnetwork.common.kafka.enums.ReactionType;
import ru.skillbox.socialnetwork.post.entity.Reaction;
import ru.skillbox.socialnetwork.post.model.projection.MyReactionProjection;
import ru.skillbox.socialnetwork.post.model.projection.ReactionCountProjection;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReactionRepository extends JpaRepository<Reaction, UUID> {

    @Query("""
    SELECT COUNT(r)
    FROM Reaction r
    WHERE r.targetId = :targetId
      AND r.targetType = :targetType
      AND r.reactionType = :reactionType
    """)
    Long likeCount(
            @Param("targetId") UUID targetId,
            @Param("targetType") ReactionTargetType targetType,
            @Param("reactionType") ReactionType reactionType);

    @Query("""
    SELECT r.targetId AS targetId,
         r.reactionType AS reactionType,
              COUNT(r) AS count
    FROM Reaction r
    WHERE r.targetId IN :targetIds
      AND r.targetType = :targetType
    GROUP BY r.targetId, r.reactionType
    """)
    List<ReactionCountProjection> findReactionCounts(
            @Param("targetIds") Collection<UUID> targetIds,
            @Param("targetType") ReactionTargetType targetType);

    @Query("""
    SELECT r.targetId AS targetId,
           r.reactionType AS reactionType
    FROM Reaction r
    WHERE r.userId = :userId
      AND r.targetType = :targetType
      AND r.targetId IN :targetIds
    """)
    List<MyReactionProjection> findMyReactions(
            @Param("userId") UUID userId,
            @Param("targetType") ReactionTargetType targetType,
            @Param("targetIds") Collection<UUID> targetIds
    );

    @Query("""
    SELECT r.reactionType
    FROM Reaction r
    WHERE r.userId = :userId
      AND r.targetId = :targetId
      AND r.targetType = :targetType
    """)
    Optional<ReactionType> myReaction(
            @Param("targetId") UUID targetId,
            @Param("userId") UUID userId,
            @Param("targetType") ReactionTargetType targetType);

    @Query("""
    SELECT r.targetId AS targetId,
         r.reactionType AS reactionType,
              COUNT(r) AS count
    FROM Reaction r
    WHERE r.targetId = :targetId
      AND r.targetType = :targetType
    GROUP BY r.targetId, r.reactionType
    """)
    List<ReactionCountProjection> findReactionCountFromTarget(
            @Param("targetId") UUID targetId,
            @Param("targetType") ReactionTargetType targetType);

    @Modifying
    @Query("""
    UPDATE Reaction r
    SET r.isDeleted = true,
        r.deletedAt = :deletedAt
    WHERE (r.targetType = 'POST' AND r.targetId = :postId)
       OR (r.targetType = 'COMMENT' AND r.targetId IN
               (
               SELECT c.id
               FROM Comment c
               WHERE c.postId = :postId
               )
           )
    """)
    void deleteTrueAllForPostAndComments(
            @Param("postId") UUID postId,
            @Param("deletedAt") LocalDateTime deletedAt);

    @Modifying
    @Query("""
    UPDATE Reaction r
    SET r.isDeleted = true,
        r.deletedAt = :deleteTime
    WHERE r.targetType = :targetType
      AND r.targetId IN :targetIds
      AND r.isDeleted = false
    """)
    void deleteTrueByTargetIdsAndTargetType(
            @Param("targetIds") Collection<UUID> targetIds,
            @Param("targetType") ReactionTargetType targetType,
            @Param("deleteTime") LocalDateTime deleteTime);

    Optional<Reaction> findByUserIdAndTargetTypeAndTargetId(UUID userId, ReactionTargetType targetType, UUID targetId);

    boolean existsByTargetIdAndTargetTypeAndIsDeletedFalse(UUID targetId, ReactionTargetType targetType);
}
