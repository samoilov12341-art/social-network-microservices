package ru.skillbox.socialnetwork.post.model.projection;

import ru.skillbox.socialnetwork.common.kafka.enums.ReactionType;

import java.util.UUID;

public interface MyReactionProjection {
    UUID getTargetId();
    ReactionType getReactionType();
}
