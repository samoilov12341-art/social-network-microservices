package ru.skillbox.socialnetwork.mc_geo.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;

@Getter
public class GeoException extends RuntimeException {

    private final HttpStatus status;
    private final CodeError code;

    public GeoException(HttpStatus status, CodeError code) {
        this.status = status;
        this.code = code;
    }
}
