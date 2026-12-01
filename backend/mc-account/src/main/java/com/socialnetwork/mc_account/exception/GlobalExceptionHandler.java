package com.socialnetwork.mc_account.exception;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import ru.skillbox.socialnetwork.common.dto.ErrorResponse;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(AccountException.class)
    public ResponseEntity<ErrorResponse> handleDialogException(AccountException e) {
        ErrorResponse response = new ErrorResponse();
        response.setStatus(e.getStatus().name());
        response.setCode(e.getCode().name());

        return ResponseEntity.status(e.getStatus()).body(response);
    }
}
