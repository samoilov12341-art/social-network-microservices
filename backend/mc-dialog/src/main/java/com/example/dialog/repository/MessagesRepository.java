package com.example.dialog.repository;

import com.example.dialog.entity.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

public interface MessagesRepository extends JpaRepository<Message, UUID> {

    @Query(value = """
    SELECT *
    FROM messages
    WHERE dialog_id = :dialogId
    ORDER BY time DESC
    LIMIT :size
    OFFSET :offset
    """, nativeQuery = true)
    List<Message> findMessages(UUID dialogId, Integer size, Integer offset);

    @Query(value = """
    SELECT COUNT(*)
    FROM messages
    WHERE dialog_id = :dialogId
    """, nativeQuery = true)
    Long countMessages(UUID dialogId);

    @Query(value = """
    SELECT COUNT(*)
    FROM messages
    WHERE dialog_id = :dialogId
      AND recipient_id = :recipientId
      AND read_status = 'SENT'
    """, nativeQuery = true)
    Long countUnread(UUID dialogId, UUID recipientId);

    @Query(value = """
    SELECT COUNT(*)
    FROM messages
    WHERE recipient_id = :recipientId
      AND read_status = 'SENT'
    """, nativeQuery = true)
    Long countUnread(UUID recipientId);

    @Modifying
    @Transactional
    @Query(value = """
    UPDATE messages
    SET read_status = 'READ'
    WHERE dialog_id = :dialogId
      AND recipient_id = :recipientId
    """, nativeQuery = true)
    void markAsRead(UUID dialogId, UUID recipientId);
}
