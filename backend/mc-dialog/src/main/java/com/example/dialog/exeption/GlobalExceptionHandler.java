package com.example.dialog.exeption;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import ru.skillbox.socialnetwork.common.dto.ErrorResponse;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(DialogException.class)
    public ResponseEntity<ErrorResponse> handleDialogException(DialogException exception) {
        ErrorResponse response = new ErrorResponse();
        response.setStatus(exception.getStatus().name());
        response.setCode(exception.getCode().name());

        return ResponseEntity.status(exception.getStatus()).body(response);
    }
}
