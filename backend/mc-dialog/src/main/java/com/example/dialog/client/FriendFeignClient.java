package com.example.dialog.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import ru.skillbox.socialnetwork.common.dto.CheckBlockedDto;

import java.util.UUID;

@FeignClient(name = "mc-friend")
public interface FriendFeignClient {

    @GetMapping("/api/v1/friends/checkBlocked/{userId}")
    CheckBlockedDto checkBlocked(
            @PathVariable("userId") UUID userId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization);
}
