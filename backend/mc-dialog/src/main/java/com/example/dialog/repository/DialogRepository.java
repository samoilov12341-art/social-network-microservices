package com.example.dialog.repository;

import com.example.dialog.entity.Dialog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DialogRepository extends JpaRepository<Dialog, UUID> {

    @Query("""
    SELECT d
    FROM Dialog d
    WHERE (d.user1 = :u1 AND d.user2 = :u2)
      OR (d.user1 = :u2 AND d.user2 = :u1)
    """)
    Optional<Dialog> findDialog(UUID u1, UUID u2);

    @Query(value = "SELECT * FROM dialog WHERE user1 = :userId OR user2 = :userId" +
            " ORDER BY updated_at DESC LIMIT :size OFFSET :offset", nativeQuery = true)
    List<Dialog> findDialogs(UUID userId, Integer size, Integer offset);

    @Query("""
    SELECT COUNT(d)
    FROM Dialog d
    WHERE d.user1 = :userId
      OR d.user2 = :userId
    """)
    Long countDialogs(UUID userId);

    @Query("""
    SELECT d
    FROM Dialog d
    WHERE d.user1 = :userId
       OR d.user2 = :userId
    """)
    List<Dialog> findAllByUserId(@Param("userId") UUID userId);
}
