package ru.skillbox.socialnetwork.post.model.projection;

import ru.skillbox.socialnetwork.common.kafka.enums.ReactionType;

import java.util.UUID;

public interface ReactionCountProjection {
    UUID getTargetId();
    ReactionType getReactionType();
    Long getCount();
}
