package com.friendships.repository;

import com.friendships.dto.MutualFriendsCount;
import com.friendships.entity.FriendShip;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface FriendRepository extends JpaRepository<FriendShip, UUID>,
                                          JpaSpecificationExecutor<FriendShip> {

    @Query("""
    SELECT DISTINCT f.dstPersonId
    FROM FriendShip f
    WHERE f.srcPersonId = :currentId
      AND f.statusCode IN ('BLOCKED', 'FRIEND', 'REQUEST_TO', 'REQUEST_FROM', 'SUBSCRIBED', 'WATCHING')
    """)
    Set<UUID> findExcludedUserIds(@Param("currentId") UUID currentId);

    @Query("""
    SELECT DISTINCT f.srcPersonId
    FROM FriendShip f
    WHERE f.dstPersonId =:userId
      AND f.statusCode = 'BLOCKED'
    """)
    Set<UUID> findUsersWhoBlockedMe(@Param("userId") UUID userId);

    @Query("""
    SELECT DISTINCT f.dstPersonId
    FROM FriendShip f
    WHERE f.srcPersonId = :currentUserId
      AND f.statusCode = 'BLOCKED'
    """)
    List<UUID> findAllBlockedUsers(@Param("currentUserId") UUID currentUserId);

    @Modifying
    @Query("""
    DELETE
    FROM FriendShip f
    WHERE (f.srcPersonId = :currentUserId AND f.dstPersonId = :userId)
    OR (f.srcPersonId = :userId AND f.dstPersonId = :currentUserId)
    """)
    int deleteFriendShips(@Param("currentUserId") UUID currentUserId, @Param("userId") UUID userId);

    @Query("""
    SELECT f.dstPersonId
    FROM FriendShip f
    WHERE f.srcPersonId = :userId
      AND f.statusCode = 'FRIEND'
    """)
    List<UUID> findAllFriendsIds(@Param("userId") UUID userId);

    @Query("""
    SELECT f.dstPersonId AS userId,
         COUNT(f.srcPersonId) AS count
    FROM FriendShip f
    WHERE f.srcPersonId IN :friendIds
      AND f.statusCode = 'FRIEND'
      AND f.dstPersonId <> :currentUserId
      AND f.dstPersonId NOT IN :excludedIds
    GROUP BY f.dstPersonId
    """)
    List<MutualFriendsCount> findFriendsOfFriendsWithCount(
            @Param("friendIds") List<UUID> friendIds,
            @Param("currentUserId") UUID currentUserId,
            @Param("excludedIds") Set<UUID> excludedIds);

    @Query("""
    SELECT COUNT(f.dstPersonId)
    FROM FriendShip f
    WHERE f.srcPersonId = :userId
      AND f.statusCode = 'FRIEND'
    """)
    Long getCountAllFriends(@Param("userId") UUID userId);

    @Query("""
    SELECT f
    FROM FriendShip f
    WHERE f.srcPersonId = :srcPersonId
      AND f.dstPersonId = :dstPersonId
    """)
    Optional<FriendShip> findCurrentFriendShips(
            @Param("srcPersonId") UUID srcPersonId,
            @Param("dstPersonId") UUID dstPersonId);

    @Modifying
    @Query("""
    DELETE FROM FriendShip f
    WHERE f.srcPersonId = :userId
       OR f.dstPersonId = :userId
    """)
    void deleteShipsForEveryone(@Param("userId") UUID userId);
}
