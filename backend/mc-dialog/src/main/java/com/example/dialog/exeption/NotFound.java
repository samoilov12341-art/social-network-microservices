package com.example.dialog.exeption;

import org.springframework.http.HttpStatus;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;

public class NotFound extends DialogException {
    public NotFound(CodeError code) {
        super(HttpStatus.NOT_FOUND, code);
    }
}
