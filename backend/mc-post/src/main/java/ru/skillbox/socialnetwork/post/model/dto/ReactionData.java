package ru.skillbox.socialnetwork.post.model.dto;

import lombok.Data;
import ru.skillbox.socialnetwork.common.kafka.enums.ReactionTargetType;
import ru.skillbox.socialnetwork.common.kafka.enums.ReactionType;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
public class ReactionData {

    private UUID userId;
    private UUID targetId;
    private ReactionTargetType targetType;
    private ReactionType reactionType;
    private LocalDateTime createAt;
}
