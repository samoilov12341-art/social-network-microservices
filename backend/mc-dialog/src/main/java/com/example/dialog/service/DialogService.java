package com.example.dialog.service;

import ru.skillbox.socialnetwork.common.dto.*;

import java.util.List;
import java.util.UUID;

public interface DialogService {

    DialogDto getDialog(UUID recipientId);

    UnreadCountRs getUnread();

    GetDialogsRs getDialogs(Integer page, Integer size, List<String> sort);

    GetMessagesRs getMessages(UUID userId, Integer page, Integer size, List<String> sort);

    SetStatusMessageReadRs markAsRead(UUID dialogId);

    void handleUserDeleted(UUID recipientId);
}
