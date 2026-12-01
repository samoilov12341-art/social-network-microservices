package com.example.dialog.service;

import com.example.dialog.entity.Dialog;
import com.example.dialog.entity.Message;
import ru.skillbox.socialnetwork.common.dto.MessageRequest;

import java.util.UUID;

public interface MessageService {

    Message send(UUID senderId, MessageRequest messageRequest);

    Message send(UUID senderId,
            MessageRequest messageRequest,
            String authorization);

    Dialog createDialog(UUID senderId, UUID recipientId);
}
