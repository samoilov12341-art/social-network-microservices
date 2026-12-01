package ru.skillbox.socialnetwork.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class EmailVerificationDto {
    private Long id;
    private Long userId;
    private String tokenHash;
    private LocalDateTime expiresAt;
    private LocalDateTime usedAt;
}
