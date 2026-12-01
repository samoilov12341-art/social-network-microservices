package com.example.dialog.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "dialog")
public class Dialog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private Long unreadCount = 0L;

    private UUID user1;//отправитель

    private UUID user2;//получатель

    private OffsetDateTime updatedAt;

    @ManyToOne
    @JoinColumn(name = "last_message_id")
    private Message lastMessage;

    @Column(name = "user1_deleted", nullable = false)
    private boolean user1Deleted = false;

    @Column(name = "user2_deleted", nullable = false)
    private boolean user2Deleted = false;
}
