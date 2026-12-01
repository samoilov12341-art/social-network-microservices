package com.example.dialog.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import ru.skillbox.socialnetwork.common.dto.MessageDto;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Setter
@Entity(name = "messages")
public class Message {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dialog_id", nullable = false)
    private Dialog dialog;

    private OffsetDateTime time;

    private String messageText;

    private UUID senderId;

    private UUID recipientId;

    @Enumerated(EnumType.STRING)
    private MessageDto.ReadStatusEnum readStatus;

}
