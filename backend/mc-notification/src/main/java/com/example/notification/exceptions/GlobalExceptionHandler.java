package com.example.notification.exceptions;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import ru.skillbox.socialnetwork.common.dto.ErrorResponse;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(NotificationException.class)
    public ResponseEntity<ErrorResponse> handleDialogException(NotificationException e) {
        ErrorResponse response = new ErrorResponse();
        response.setCode(e.getCode().name());
        response.setStatus(e.getStatus().name());

        return ResponseEntity.status(e.getStatus()).body(response);
    }
}
