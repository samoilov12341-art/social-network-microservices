package ru.skillbox.socialnetwork.mc_geo.security;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import ru.skillbox.socialnetwork.mc_geo.config.FeignConfig;

@FeignClient(name = "mc-auth", configuration = FeignConfig.class)
public interface AuthClient {

    @GetMapping("/api/v1/auth/validate")
    Boolean validateToken(@RequestHeader("Authorization") String token);
}
