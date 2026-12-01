package com.example.notification.controller;

import com.example.notification.service.NotificationService;
import org.springframework.http.ResponseEntity;
import ru.skillbox.socialnetwork.common.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import ru.skillbox.socialnetwork.common.kafka.enums.NotificationType;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping("/page")
    public NotificationResponse getPage(@RequestParam(defaultValue = "0") int page,
                                        @RequestParam(defaultValue = "10") int size,
                                        @RequestParam(required = false) String sort) {
        return notificationService.getPage(page, size, sort);
    }

    @PutMapping("/readed")
    public NotificationResponse markAsRead() {
        return notificationService.markAsReadAll();
    }

    @PutMapping("/id/{notificationId}/readed")
    public NotificationResponse markAsReadId(@PathVariable UUID notificationId) {
        return notificationService.markAsReadNotificationId(notificationId);
    }

    @PutMapping("/type/{notificationType}/readed")
    public ResponseEntity<Integer> markAsReadByType(
            @PathVariable NotificationType notificationType) {
        return ResponseEntity.ok(notificationService.markAsReadByType(notificationType));
    }

    @PutMapping("/{notificationType}/{authorId}/readed")
    public ResponseEntity<Integer> markAsReadByAuthorAndType(
            @PathVariable NotificationType notificationType,
            @PathVariable UUID authorId) {
        int count = notificationService.markAsReadByAuthorAndType(
                authorId,
                notificationType
        );

        return ResponseEntity.ok(count);
    }

    @GetMapping("/settings")
    public NotificationSettingsDto getSettings() {
        return notificationService.getSettings();
    }

    @PutMapping("/settings")
    public DefaultRs updateSettings(@RequestBody SettingRq request) {
        return notificationService.updateSettings(request);
    }

    @GetMapping("/count")
    public NotificationCountRs getCount() {
        return notificationService.getCount();
    }
}


