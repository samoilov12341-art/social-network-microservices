package ru.skillbox.socialnetwork.post.model.dto;

import lombok.Data;
import ru.skillbox.socialnetwork.common.dto.ReactionInfo;

import java.util.List;

@Data
public class ReactionEntityInfo {

    private Boolean active;
    private Long quantity;
    private String reaction;
    private List<ReactionInfo> reactionsInfo;
}
