package com.friendships.client;

import com.friendships.configuration.FeignConfig;
import com.friendships.dto.AccountSearchRequest;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.cloud.openfeign.SpringQueryMap;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;
import ru.skillbox.socialnetwork.common.dto.AccountDto;
import ru.skillbox.socialnetwork.common.dto.PageAccountDto;

import java.util.List;
import java.util.UUID;

@FeignClient(name = "mc-account", configuration = FeignConfig.class)
public interface AccountFeignClient {
    @GetMapping("/api/v1/account/{id}")
    AccountDto getAccountById(@PathVariable UUID id);

    @GetMapping("/api/v1/account/search")
    PageAccountDto getAccountsByFilter(@SpringQueryMap AccountSearchRequest request, Pageable pageable);

    @PostMapping("/api/v1/account/find")
    List<AccountDto> getAccountsIds(@RequestBody @NotEmpty List<UUID> ids);
}
