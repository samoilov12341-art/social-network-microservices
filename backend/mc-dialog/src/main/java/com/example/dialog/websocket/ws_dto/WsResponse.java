package com.example.dialog.websocket.ws_dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record WsResponse(WsType type, WsCode code, Integer status, String message) {
    public WsResponse(WsType type, WsCode code) {
        this(type, code, null, null);
    }
}
