package com.example.dialog.service.impl;

import com.example.dialog.security.SecurityUtils;
import com.example.dialog.entity.Dialog;
import com.example.dialog.mapper.DialogMapper;
import com.example.dialog.mapper.MessageMapper;
import com.example.dialog.repository.DialogRepository;
import com.example.dialog.repository.MessagesRepository;
import com.example.dialog.service.DialogService;
import com.example.dialog.service.MessageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.skillbox.socialnetwork.common.dto.*;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class DialogServiceImpl implements DialogService {

    private final DialogRepository dialogRepository;
    private final MessagesRepository messagesRepository;
    private final DialogMapper dialogMapper;
    private final MessageMapper messageMapper;
    private final MessageService messageService;

    @Override
    public DialogDto getDialog(UUID recipientId) {
        UUID currentUserId = SecurityUtils.getCurrentUserId();

        Dialog dialog = dialogRepository.findDialog(
                currentUserId,
                recipientId)
                .orElseGet(() -> messageService.createDialog(
                        currentUserId,
                        recipientId));

        return dialogMapper.dialogToDialogDto(dialog);
    }

    @Override
    public GetDialogsRs getDialogs(Integer page, Integer size, List<String> sort) {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        Integer offset = page * size;
        List<DialogDto> dialogDtos = dialogRepository.findDialogs(currentUserId, size, offset).stream()
                .map(dialogMapper::dialogToDialogDto)
                .toList();

        Long total = dialogRepository.countDialogs(currentUserId);

        return dialogMapper.dialogsToGetDialogRs(dialogDtos, total, page, size);
    }

    @Override
    public GetMessagesRs getMessages(UUID recipientId, Integer page, Integer size, List<String> sort) {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        Dialog dialog = dialogRepository.findDialog(currentUserId, recipientId)
                .orElseGet(() -> messageService.createDialog(currentUserId, recipientId));
        Integer offset = page * size;

        List<MessageDto> messageDtos = messagesRepository.findMessages(dialog.getId(), size, offset).stream()
                .map(messageMapper::messageToMessageDto)
                .toList();
        Long total = messagesRepository.countMessages(dialog.getId());
        Long unreadCount = messagesRepository.countUnread(dialog.getId(), SecurityUtils.getCurrentUserId());

        return messageMapper.messagesToGetMessagesRs(messageDtos, total, page, size, unreadCount);
    }

    @Override
    public UnreadCountRs getUnread() {
        Long count = messagesRepository.countUnread(SecurityUtils.getCurrentUserId());
        UnreadCountDto dto = new UnreadCountDto();
        dto.setCount(count);

        UnreadCountRs response = new UnreadCountRs();
        response.setTimestamp(System.currentTimeMillis());
        response.setData(dto);

        return response;
    }

    @Override
    public SetStatusMessageReadRs markAsRead(UUID dialogId) {
        UUID currentUserId = SecurityUtils.getCurrentUserId();

        messagesRepository.markAsRead(dialogId, currentUserId);
        SetStatusMessageReadRs statusResponse = new SetStatusMessageReadRs();
        statusResponse.setTimestamp(System.currentTimeMillis());

        SetStatusMessageReadDto statusDto = new SetStatusMessageReadDto();
        statusDto.setMessage("read");
        statusResponse.setData(statusDto);

        return statusResponse;
    }

    @Override
    @Transactional
    public void handleUserDeleted(UUID userId) {
        List<Dialog> dialogs = dialogRepository.findAllByUserId(userId);

        for (Dialog dialog : dialogs) {
            if (userId.equals(dialog.getUser1())) {
                dialog.setUser1Deleted(true);
            }

            if (userId.equals(dialog.getUser2())) {
                dialog.setUser2Deleted(true);
            }
        }
        log.info("Marked {} dialogs for deleted user: {}",
                dialogs.size(),
                userId);
    }
}
