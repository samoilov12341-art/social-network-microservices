package com.example.dialog.exeption;

import lombok.Getter;
import org.springframework.http.HttpStatus;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;

@Getter
public class DialogException extends RuntimeException {

    private final HttpStatus status;
    private final CodeError code;

    public DialogException(HttpStatus status, CodeError code) {
        this.status = status;
        this.code = code;
    }
}
