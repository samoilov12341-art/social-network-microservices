package ru.skillbox.socialnetwork.auth.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import ru.skillbox.socialnetwork.common.dto.ErrorResponse;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(AuthException.class)
    public ResponseEntity<ErrorResponse> handleAuthException(AuthException e) {
        ErrorResponse response = new ErrorResponse();
        response.setStatus(e.getStatus().name());
        response.setCode(e.getCode().name());

        return ResponseEntity.status(e.getStatus()).body(response);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleRegisterValidException(MethodArgumentNotValidException e) {

        FieldError fieldError = e.getBindingResult().getFieldErrors()
                .stream()
                .findFirst()
                .orElse(null);
        CodeError code = fieldError == null
                ? CodeError.VALIDATION_ERROR
                : switch (fieldError.getField()) {
            case "email" -> CodeError.EMAIL_INCORRECT;
            case "firstName" -> CodeError.FIRST_NAME_INCORRECT;
            case "lastName" -> CodeError.LAST_NAME_INCORRECT;
            case "password1", "password2" -> CodeError.PASSWORD_INCORRECT;
            default -> CodeError.VALIDATION_ERROR;
        };


        ErrorResponse response = new ErrorResponse();
        response.setStatus(HttpStatus.BAD_REQUEST.name());
        response.setCode(code.name());

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }
}
