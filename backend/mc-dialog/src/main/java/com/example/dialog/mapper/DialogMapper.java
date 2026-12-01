package com.example.dialog.mapper;

import com.example.dialog.entity.Dialog;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ru.skillbox.socialnetwork.common.dto.DialogDto;
import ru.skillbox.socialnetwork.common.dto.GetDialogsRs;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class DialogMapper {

    private final MessageMapper messageMapper;

    public GetDialogsRs dialogsToGetDialogRs(List<DialogDto> dialogs,
                                             Long total,
                                             Integer page,
                                             Integer size) {
        GetDialogsRs getDialogsRs = new GetDialogsRs();
        getDialogsRs.setId(UUID.randomUUID());
        getDialogsRs.setContent(dialogs);
        getDialogsRs.setPerPage(size);
        getDialogsRs.setOffset((long)page * size);
        getDialogsRs.setTotal(total);
        getDialogsRs.setTimestamp(System.currentTimeMillis());

        return getDialogsRs;
    }

    public DialogDto dialogToDialogDto(Dialog dialog) {
        DialogDto dialogDto = new DialogDto();
        dialogDto.setId(dialog.getId());
        dialogDto.setConversationPartner1(dialog.getUser1());
        dialogDto.setConversationPartner2(dialog.getUser2());
        dialogDto.setUnreadCount(dialog.getUnreadCount());
        dialogDto.setUser1Deleted(dialog.isUser1Deleted());
        dialogDto.setUser2Deleted(dialog.isUser2Deleted());

        if (dialog.getLastMessage() != null) {
            dialogDto.setLastMessage(messageMapper.messageToMessageDto(dialog.getLastMessage()));
        }

        return dialogDto;
    }
}
