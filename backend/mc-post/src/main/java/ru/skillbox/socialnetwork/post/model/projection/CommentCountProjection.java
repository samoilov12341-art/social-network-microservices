package ru.skillbox.socialnetwork.post.model.projection;

import java.util.UUID;

public interface CommentCountProjection {
    UUID getTargetId();
    Long getCount();
}
