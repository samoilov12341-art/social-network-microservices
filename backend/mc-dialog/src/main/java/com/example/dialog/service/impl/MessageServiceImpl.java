package com.example.dialog.service.impl;

import com.example.dialog.client.AccountFeignClient;
import com.example.dialog.entity.Dialog;
import com.example.dialog.entity.Message;
import com.example.dialog.exeption.BadRequest;
import com.example.dialog.exeption.Gone;
import com.example.dialog.exeption.NotFound;
import com.example.dialog.mapper.MessageMapper;
import com.example.dialog.repository.DialogRepository;
import com.example.dialog.repository.MessagesRepository;
import com.example.dialog.service.MessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.skillbox.socialnetwork.common.dto.MessageRequest;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;

import java.time.OffsetDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MessageServiceImpl implements MessageService {

    private final MessagesRepository messagesRepository;
    private final MessageMapper messageMapper;
    private final DialogRepository dialogRepository;
    private final AccountFeignClient accountFeignClient;

    @Override
    @Transactional
    public Message send(UUID senderId, MessageRequest messageRequest) {
        return sendInternal(senderId, messageRequest, null);
    }

    @Override
    @Transactional
    public Message send(
            UUID senderId,
            MessageRequest messageRequest,
            String authorization
    ) {
        return sendInternal(senderId, messageRequest, authorization);
    }

    @Override
    public Dialog createDialog(UUID senderId, UUID recipientId) {
        if (Boolean.TRUE.equals(accountFeignClient.accountIsDeleted(recipientId, null))) {
            throw new Gone(CodeError.NOT_POSSIBLE_SEND_MESSAGE_DELETED_USER);
        }
        if (Boolean.TRUE.equals(accountFeignClient.accountIsDeleted(senderId, null))) {
            throw new Gone(CodeError.YOUR_ACCOUNT_DELETED);
        }

        Dialog dialog = new Dialog();
        dialog.setUpdatedAt(OffsetDateTime.now());
        dialog.setUser1(senderId);
        dialog.setUser2(recipientId);

        return dialogRepository.save(dialog);
    }

    private void validateParticipants(
            Dialog dialog,
            UUID senderId,
            UUID recipientId) {
        if (isDeleted(dialog, senderId)) {
            throw new Gone(CodeError.SENDING_MESSAGES_DELETED_ACCOUNT);
        }
        if (isDeleted(dialog, recipientId)) {
            throw new Gone(CodeError.NOT_POSSIBLE_SEND_MESSAGE_DELETED_USER);
        }
    }

    private boolean isDeleted(Dialog dialog, UUID userId) {
        if (userId.equals(dialog.getUser1())) {
            return dialog.isUser1Deleted();
        }
        if (userId.equals(dialog.getUser2())) {
            return dialog.isUser2Deleted();
        }
        throw new BadRequest(CodeError.USER_NOT_PARTICIPANT_DIALOGUE);
    }

    private Message sendInternal(
            UUID senderId,
            MessageRequest messageRequest,
            String authorization) {
        UUID recipientId = messageRequest.getRecipientId();
        if (recipientId == null) {
            throw new NotFound(CodeError.ACCOUNT_NOT_FOUND);
        }
        if (senderId.equals(recipientId)) {
            throw new BadRequest(CodeError.SEND_MESSAGE_TO_YOURSELF);
        }
        if (Boolean.TRUE.equals(
                accountFeignClient.accountIsDeleted(senderId, authorization))) {
            throw new Gone(CodeError.YOUR_ACCOUNT_DELETED);
        }
        if (Boolean.TRUE.equals(
                accountFeignClient.accountIsDeleted(recipientId, authorization))) {
            throw new Gone(CodeError.RECIPIENT_ACCOUNT_DELETED);
        }

        Dialog dialog = dialogRepository.findDialog(senderId, recipientId)
                .orElseGet(() -> saveDialog(senderId, recipientId));
        validateParticipants(dialog, senderId, recipientId);
        Message message = messageMapper.requestToMessage(
                messageRequest,
                dialog,
                senderId,
                recipientId
        );

        Message saved = messagesRepository.save(message);
        if (!senderId.equals(recipientId)) {
            dialog.setUnreadCount(dialog.getUnreadCount() + 1);
        }
        dialog.setUpdatedAt(OffsetDateTime.now());
        dialog.setLastMessage(saved);
        dialogRepository.save(dialog);

        return saved;
    }

    private Dialog saveDialog(UUID senderId, UUID recipientId) {
        Dialog dialog = new Dialog();
        dialog.setUpdatedAt(OffsetDateTime.now());
        dialog.setUser1(senderId);
        dialog.setUser2(recipientId);

        return dialogRepository.save(dialog);
    }
}
