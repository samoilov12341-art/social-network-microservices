package com.example.dialog.kafka.consumer;

import com.example.dialog.service.DialogService;
import com.example.dialog.websocket.WebSocketSessionContainer;
import com.example.dialog.websocket.ws_dto.WsCode;
import com.example.dialog.websocket.ws_dto.WsResponse;
import com.example.dialog.websocket.ws_dto.WsType;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import ru.skillbox.socialnetwork.common.kafka.UserDeletedEvent;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AccountConsumerService {

    private final DialogService dialogService;
    private final WebSocketSessionContainer sessionContainer;
    private final ObjectMapper objectMapper;

    @KafkaListener(
            topics = "user-deleted",
            groupId = "dialog_id",
            containerFactory = "dialogDeletedKafkaListenerContainerFactory"
    )
    public void handleAccountDeleted(UserDeletedEvent event) {
        if (event == null || event.userId() == null) {
            log.warn("Invalid user deleted event: {}", event);
            return;
        }

        UUID userId = event.userId();
        log.info("Received user deleted event for userId: {}",
                event.userId());
        dialogService.handleUserDeleted(userId);
        closeUserSessions(userId);
    }

    private void closeUserSessions(UUID userId) {
        for (WebSocketSession session : sessionContainer.getSessions(userId)) {
            try {
                if (session.isOpen()) {
                    WsResponse response = new WsResponse(
                            WsType.ERROR,
                            WsCode.ACCOUNT_DELETED,
                            HttpStatus.GONE.value(),
                            CodeError.YOUR_ACCOUNT_DELETED.name()
                    );
                    try {
                        session.sendMessage(
                                new TextMessage(objectMapper.writeValueAsString(response))
                        );
                    } catch (Exception e) {
                        log.warn("Failed to send account deleted event: {}", userId, e);
                    }
                    try {
                        if (session.isOpen()) {
                            session.close(CloseStatus.POLICY_VIOLATION);
                        }
                    } catch (Exception e) {
                        log.warn("Failed to close WebSocket session: {}", userId, e);
                    }
                }
            } finally {
                sessionContainer.removeSession(userId, session);
            }
        }
    }
}
