package com.example.dialog.controller;

import com.example.dialog.service.DialogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.skillbox.socialnetwork.common.dto.*;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/dialogs")
@RequiredArgsConstructor
public class DialogController {

    private final DialogService dialogService;

    @GetMapping("/unread")
    public ResponseEntity<UnreadCountRs> getUnread() {
        return ResponseEntity.ok(dialogService.getUnread());
    }

    @PutMapping("/{dialogId}")
    public ResponseEntity<SetStatusMessageReadRs> markAsRead(@PathVariable UUID dialogId) {
        return ResponseEntity.ok(dialogService.markAsRead(dialogId));
    }

    @GetMapping
    public ResponseEntity<GetDialogsRs> getDialogs(
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "50") Integer size,
            @RequestParam(required = false) List<String> sort) {
        return ResponseEntity.ok(dialogService.getDialogs(page, size, sort));
    }

    @GetMapping("/recipientId/{recipientId}")
    public ResponseEntity<DialogDto> findOrCreateDialog(@PathVariable UUID recipientId) {
        return ResponseEntity.ok(dialogService.getDialog(recipientId));
    }

    @GetMapping("/messages")
    public ResponseEntity<GetMessagesRs> getMessages(
            @RequestParam UUID recipientId,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "50") Integer size,
            @RequestParam(required = false) List<String> sort) {
        return ResponseEntity.ok(dialogService.getMessages(recipientId, page, size, sort));
    }
}