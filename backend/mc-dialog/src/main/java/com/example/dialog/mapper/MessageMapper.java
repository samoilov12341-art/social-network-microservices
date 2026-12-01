package com.example.dialog.mapper;

import com.example.dialog.entity.Dialog;
import com.example.dialog.entity.Message;
import org.springframework.stereotype.Component;
import ru.skillbox.socialnetwork.common.dto.GetMessagesRs;
import ru.skillbox.socialnetwork.common.dto.MessageDto;
import ru.skillbox.socialnetwork.common.dto.MessageRequest;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Component
public class MessageMapper {

    public GetMessagesRs messagesToGetMessagesRs(List<MessageDto> content,
                                                 Long total,
                                                 Integer page,
                                                 Integer size,
                                                 Long unreadCount) {
        GetMessagesRs messagesRs = new GetMessagesRs();
        messagesRs.setContent(content);
        messagesRs.setUnreadCount(unreadCount);
        messagesRs.setOffset((long)page * size);
        messagesRs.setTimestamp(System.currentTimeMillis());
        messagesRs.setTotalPages((int) Math.ceil((double)total / size));
        messagesRs.setPerPage(size);
        messagesRs.setTotal(total);

        return messagesRs;
    }

    public MessageDto messageToMessageDto(Message message) {
        MessageDto messageDto = new MessageDto();
        messageDto.setId(message.getId());
        messageDto.setMessageText(message.getMessageText());

        UUID dialogId = message.getDialog() != null
                ? message.getDialog().getId()
                : null;

        messageDto.setDialogId(dialogId);
        messageDto.setTime(message.getTime());
        messageDto.setConversationPartner1(message.getSenderId());
        messageDto.setConversationPartner2(message.getRecipientId());
        messageDto.setReadStatus(message.getReadStatus());
        messageDto.setStubDate(false);
        messageDto.setDate(message.getTime() != null
                ? message.getTime().toLocalDate().toString()
                : null);
        return messageDto;
    }

    public Message requestToMessage(MessageRequest request,
                                    Dialog dialog,
                                    UUID senderId,
                                    UUID recipientId) {
        Message message = new Message();
        message.setSenderId(senderId);
        message.setRecipientId(recipientId);
        message.setDialog(dialog);
        message.setMessageText(request.getData().getMessageText());
        message.setReadStatus(MessageDto.ReadStatusEnum.SENT);
        message.setTime(OffsetDateTime.now());

        return message;
    }
}
