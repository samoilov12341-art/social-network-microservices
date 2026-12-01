package com.friendships.exception;

import com.friendships.exception.feign.ErrorFeignResponse;
import com.friendships.exception.feign.FeignClientException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import ru.skillbox.socialnetwork.common.dto.ErrorResponse;

@RestControllerAdvice
public class GlobalHandlerException {

    @ExceptionHandler(FriendException.class)
    public ResponseEntity<ErrorResponse> handlerFriendException(FriendException e) {
        ErrorResponse response = new ErrorResponse();
        response.setStatus(e.getStatus().name());
        response.setCode(e.getCode().name());

        return ResponseEntity.status(e.getStatus()).body(response);
    }

    @ExceptionHandler(FeignClientException.class)
    public ResponseEntity<ErrorFeignResponse> handlerFriendException(FeignClientException e) {
        return ResponseEntity
                .status(e.getStatus())
                .body(new ErrorFeignResponse(e.getStatus(), e.getMessage()));
    }
}
