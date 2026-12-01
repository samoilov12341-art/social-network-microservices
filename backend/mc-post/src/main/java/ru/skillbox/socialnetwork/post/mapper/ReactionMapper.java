package ru.skillbox.socialnetwork.post.mapper;

import org.springframework.stereotype.Component;
import ru.skillbox.socialnetwork.common.dto.ReactionDto;
import ru.skillbox.socialnetwork.post.model.dto.ReactionEntityInfo;

@Component
public class ReactionMapper {

    public ReactionDto toDto(ReactionEntityInfo info) {
        if (info == null) {
            return null;
        }
        ReactionDto dto = new ReactionDto();
        dto.setActive(info.getActive());
        dto.setQuantity(info.getQuantity());
        dto.setReaction(info.getReaction());
        dto.setReactionsInfo(info.getReactionsInfo());

        return dto;
    }
}
