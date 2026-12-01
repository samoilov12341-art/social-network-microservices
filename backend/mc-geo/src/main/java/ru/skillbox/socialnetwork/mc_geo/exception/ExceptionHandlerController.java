package ru.skillbox.socialnetwork.mc_geo.exception;

import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import ru.skillbox.socialnetwork.common.dto.ErrorResponse;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;

@RestControllerAdvice
@Slf4j
public class ExceptionHandlerController {

    @ExceptionHandler(GeoException.class)
    public ResponseEntity<ErrorResponse> geoException(GeoException e) {
        ErrorResponse response = new ErrorResponse();
        response.setStatus(e.getStatus().name());
        response.setCode(e.getCode().name());

        return ResponseEntity.status(e.getStatus()).body(response);
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<ErrorResponse> notFound(EntityNotFoundException ex) {
        log.error("Ошибка при попытке получить сущность: ", ex);

        ErrorResponse response = new ErrorResponse();
        response.setStatus(HttpStatus.NOT_FOUND.name());
        response.setCode(CodeError.ERROR_RECEIVING_THE_OBJECT.name());

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResourceFound(NoResourceFoundException ex) {
        log.error("Ошибка при попытке обратиться по пути: ", ex);

        ErrorResponse response = new ErrorResponse();
        response.setStatus(HttpStatus.NOT_FOUND.name());
        response.setCode(CodeError.RESOURCE_NOT_FOUND.name());

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> isValid(ConstraintViolationException ex) {
        log.error("Ошибка валидации: ", ex);

        ErrorResponse response = new ErrorResponse();
        response.setStatus(HttpStatus.BAD_REQUEST.name());
        response.setCode(CodeError.VALIDATION_ERROR.name());

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ErrorResponse> connection(DataAccessException ex) {
        log.error("Ошибка подключения: ", ex);

        ErrorResponse response = new ErrorResponse();
        response.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.name());
        response.setCode(CodeError.DATA_ACCESS_ERROR.name());

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> allExceptions(Exception ex) {
        log.error("Необработанная ошибка: ", ex);

        ErrorResponse response = new ErrorResponse();
        response.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.name());
        response.setCode(CodeError.INTERNAL_SERVER_ERROR.name());

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }
}
