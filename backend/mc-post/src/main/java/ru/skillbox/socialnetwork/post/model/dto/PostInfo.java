package ru.skillbox.socialnetwork.post.model.dto;

import lombok.Data;
import ru.skillbox.socialnetwork.common.dto.ReactionInfo;
import ru.skillbox.socialnetwork.common.kafka.enums.ReactionType;

import java.util.List;

@Data
public class PostInfo {

    private Long commentsCount;
    private Long likeCount;
    private ReactionType myReactionType;
    private Boolean myLike;
    private Boolean isBlocked;
    private List<ReactionInfo> reactionsInfo;
}
