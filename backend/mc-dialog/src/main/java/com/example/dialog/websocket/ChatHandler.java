package com.example.dialog.websocket;

import com.example.dialog.client.AccountFeignClient;
import com.example.dialog.client.FriendFeignClient;
import com.example.dialog.entity.Message;
import com.example.dialog.exeption.DialogException;
import com.example.dialog.kafka.produser.NotificationProducerService;
import com.example.dialog.mapper.MessageMapper;
import com.example.dialog.security.SecurityUtils;
import com.example.dialog.service.MessageService;
import com.example.dialog.websocket.ws_dto.WsCode;
import com.example.dialog.websocket.ws_dto.WsResponse;
import com.example.dialog.websocket.ws_dto.WsType;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import ru.skillbox.socialnetwork.common.dto.CheckBlockedDto;
import ru.skillbox.socialnetwork.common.dto.MessageDto;
import ru.skillbox.socialnetwork.common.dto.MessageRequest;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class ChatHandler extends TextWebSocketHandler {

    private final ObjectMapper objectMapper;
    private final WebSocketSessionContainer sessionContainer;
    private final MessageService messageService;
    private final NotificationProducerService notificationProducer;
    private final MessageMapper messageMapper;
    private final FriendFeignClient friendFeignClient;
    private final AccountFeignClient accountFeignClient;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        UUID senderId = (UUID) session.getAttributes().get("userId");
        String jwt = (String) session.getAttributes().get("jwt");

        if (senderId == null || jwt == null || jwt.isBlank()) {
            closeSession(session, CloseStatus.NOT_ACCEPTABLE);
            return;
        }

        sessionContainer.addSession(senderId, session);

        try {
            Boolean deleted = accountFeignClient.accountIsDeleted(senderId, "Bearer " + jwt);

            if (!Boolean.FALSE.equals(deleted)) {
                sendAccountDeleted(session);
                closeSession(session, CloseStatus.POLICY_VIOLATION);
                sessionContainer.removeSession(senderId, session);
                return;
            }

            log.info("WebSocket connected: {}", senderId);

        } catch (Exception e) {
            log.error("Failed to verify account status for userId: {}", senderId, e);
            closeSession(session, CloseStatus.SERVER_ERROR);
            sessionContainer.removeSession(senderId, session);
        }
    }

    @Override
    public void afterConnectionClosed(
            WebSocketSession session,
            CloseStatus status) {

        UUID userId = (UUID) session.getAttributes().get("userId");

        if (userId != null) {
            sessionContainer.removeSession(userId, session);
            System.out.println("WS DISCONNECTED: " + userId + ", status = " + status);
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        MessageRequest request = objectMapper.readValue(message.getPayload(), MessageRequest.class);

        if (!"MESSAGE".equals(request.getType())) {
            sendError(session, "UNKNOWN_TYPE", request.getType());
            return;
        }

        UUID senderId = (UUID) session.getAttributes().get("userId");
        String jwt = (String) session.getAttributes().get("jwt");

        if (senderId == null || jwt == null || jwt.isBlank()) {
            session.close(CloseStatus.NOT_ACCEPTABLE);
            return;
        }

        Authentication auth = new UsernamePasswordAuthenticationToken(
                senderId,
                "Bearer " + jwt,
                List.of()
        );
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);

        try {
            SecurityContextHolder.setContext(context);
            handleMessage(session, request);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }


    private void handleMessage(WebSocketSession session, MessageRequest request) {
        UUID senderId = (UUID) session.getAttributes().get("userId");
        UUID recipientId = request.getRecipientId();
        String jwt = (String) session.getAttributes().get("jwt");
        String authorization = "Bearer " + jwt;

        if (senderId == null || jwt == null || jwt.isBlank()) {
            closeSession(session, CloseStatus.NOT_ACCEPTABLE);
            return;
        }

        Message save;
        try {
            CheckBlockedDto blocked = friendFeignClient.checkBlocked(
                    recipientId,
                    authorization
            );
            if (Boolean.TRUE.equals(blocked.getUser())) {
                sendError(session, WsCode.RECIPIENT_BLOCKED);
                return;
            }
            if (Boolean.TRUE.equals(blocked.getCurrentUser())) {
                sendError(session, WsCode.SENDER_BLOCKED);
                return;
            }
            save = messageService.send(senderId, request, authorization);
        } catch (DialogException e) {
            sendError(session, e);
            return;
        }

        String text = save.getMessageText();
        String preview = text == null ? ""
                : text.length() <= 40
                ? text
                : text.substring(0, 37) + "...";

        notificationProducer.sendMessageEvent(
                UUID.randomUUID(),
                save.getSenderId(),
                save.getRecipientId(),
                save.getDialog().getId(),
                save.getId(),
                preview,
                save.getTime().toLocalDateTime());

        MessageDto messageDto = messageMapper.messageToMessageDto(save);

        for (WebSocketSession ws : sessionContainer.getSessions(recipientId)) {
            if (!ws.isOpen()) {
                continue;
            }

            try {
                Map<String, Object> response = Map.of(
                        "type", "MESSAGE",
                        "data", messageDto
                );

                ws.sendMessage(
                        new TextMessage(objectMapper.writeValueAsString(response))
                );
            } catch (Exception e) {
                log.warn("Failed to send message to recipient: {}", recipientId, e);
            }
        }
        try {
            Map<String, Object> response = Map.of(
                    "type", "MESSAGE_SENT",
                    "data", messageDto
            );

            session.sendMessage(new TextMessage(
                    objectMapper.writeValueAsString(response)
            ));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void sendError(WebSocketSession session, String code, String message) {
        try {
            session.sendMessage(new TextMessage("""
        {
          "type": "ERROR",
          "code": "%s",
          "message": "%s"
        }
        """.formatted(code, message)));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void sendError(WebSocketSession session, WsCode code) {
        try {
            WsResponse response = new WsResponse(WsType.ERROR, code);
            session.sendMessage(new TextMessage(objectMapper.writeValueAsBytes(response)));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void sendError(WebSocketSession session, DialogException exception) {
        WsCode wsCode = switch (exception.getCode()) {
            case YOUR_ACCOUNT_DELETED,
                 SENDING_MESSAGES_DELETED_ACCOUNT ->
                    WsCode.ACCOUNT_DELETED;

            case RECIPIENT_ACCOUNT_DELETED,
                 NOT_POSSIBLE_SEND_MESSAGE_DELETED_USER ->
                    WsCode.RECIPIENT_ACCOUNT_DELETED;

            default -> null;
        };

        WsResponse response = new WsResponse(
                WsType.ERROR,
                wsCode,
                exception.getStatus().value(),
                exception.getCode().name()
        );

        try {
            session.sendMessage(
                    new TextMessage(objectMapper.writeValueAsString(response))
            );
        } catch (Exception e) {
            log.warn("Failed to send WebSocket error", e);
        }
    }

    private void sendAccountDeleted(WebSocketSession session) {
        try {
            WsResponse response = new WsResponse(
                    WsType.ERROR,
                    WsCode.ACCOUNT_DELETED,
                    HttpStatus.GONE.value(),
                    CodeError.YOUR_ACCOUNT_DELETED.name()
            );

            session.sendMessage(
                    new TextMessage(objectMapper.writeValueAsString(response))
            );
        } catch (Exception e) {
            log.warn("Failed to notify client about deleted account", e);
        }
    }

    private void closeSession(WebSocketSession session, CloseStatus status) {
        try {
            if (session.isOpen()) {
                session.close(status);
            }
        } catch (Exception e) {
            log.warn("Failed to close WebSocket session", e);
        }
    }
}
