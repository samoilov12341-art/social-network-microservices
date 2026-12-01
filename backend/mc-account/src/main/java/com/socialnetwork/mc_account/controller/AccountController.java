package com.socialnetwork.mc_account.controller;

import com.socialnetwork.mc_account.dto.AccountSearchRequest;
import com.socialnetwork.mc_account.exception.*;
import com.socialnetwork.mc_account.service.AccountService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import ru.skillbox.socialnetwork.common.dto.AccountByFilterDto;
import ru.skillbox.socialnetwork.common.dto.AccountDto;
import ru.skillbox.socialnetwork.common.dto.PageAccountDto;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;

import java.util.List;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/account")
@RequiredArgsConstructor
@Slf4j
public class AccountController {

    private static final String DEFAULT_PAGE = "0";
    private static final String DEFAULT_SIZE = "20";
    private static final int MIN_PAGE = 0;
    private static final int MIN_SIZE = 1;
    private static final int MAX_SIZE = 100;

    private final AccountService accountService;

    @GetMapping("/me")
    public AccountDto getCurrentAccount() {
        return accountService.getCurrentAccount();
    }

    @PutMapping("/me")
    public AccountDto editCurrentAccount(@Valid @RequestBody AccountDto accountDto) {
        return accountService.updateCurrentAccount(accountDto);
    }

    @DeleteMapping("/me")
    public String deleteCurrentAccount() {
        return accountService.deleteCurrentAccount();
    }

    @PutMapping("/block/{id}")
    public String blockAccountById(@PathVariable UUID id) {
        return accountService.blockAccountById(id);
    }

    @DeleteMapping("/block/{id}")
    public String unblockAccountById(@PathVariable UUID id) {
        return accountService.unblockAccountById(id);
    }

    @GetMapping
    public PageAccountDto getAllAccounts(
            @RequestParam(defaultValue = DEFAULT_PAGE) @Min(MIN_PAGE) Integer page,
            @RequestParam(defaultValue = DEFAULT_SIZE) @Min(MIN_SIZE) @Max(MAX_SIZE) Integer size
    ) {
        return accountService.getAllAccounts(page, size);
    }

    @PostMapping
    public AccountDto createAccount(@Valid @RequestBody AccountDto accountDto) {
        return accountService.createAccount(accountDto);
    }

    @PostMapping("/searchByFilter")
    public PageAccountDto searchAccountsByFilter(@Valid @RequestBody AccountByFilterDto filterDto) {
        return accountService.searchAccountsByFilter(filterDto);
    }

    @PostMapping("/find")
    public List<AccountDto> getAccountsByIds(@RequestBody @NotEmpty List<UUID> ids) {
        return accountService.getAccountsByIds(ids);
    }

    @GetMapping("/search")
    public PageAccountDto searchAccounts(
            @ModelAttribute AccountSearchRequest request,
            @PageableDefault(size = 10) Pageable pageable
    ) {
        return accountService.searchAccounts(request, pageable);
    }

    @GetMapping("/by-city")
    public List<AccountDto> getAccountsByCity(@RequestParam String city) {
        return accountService.getAccountsByCity(city);
    }

    @GetMapping("/by-age")
    public List<AccountDto> getAccountsByAge(
            @RequestParam @Min(0) Integer ageFrom,
            @RequestParam @Min(0) Integer ageTo
    ) {
        return accountService.getAccountsByAge(ageFrom, ageTo);
    }

    @GetMapping("/active")
    public List<AccountDto> getActiveAccounts() {
        return accountService.getActiveAccounts();
    }

    @GetMapping("/accountIds")
    public List<UUID> getAccountIds() {
        return accountService.getAccountIds();
    }

    @GetMapping("/{id}")
    public AccountDto getAccountById(@PathVariable String id) {
        if (id == null || id.isBlank() || "undefined".equalsIgnoreCase(id)) {
            throw new NotFound(CodeError.ACCOUNT_NOT_FOUND);
        }

        return accountService.getAccountById(UUID.fromString(id));
    }

    @GetMapping("/isDeleted/{id}")
    public ResponseEntity<Boolean> accountIsDeleted(@PathVariable("id") UUID userId) {
        return ResponseEntity.ok(accountService.isDeletedByUserId(userId));
    }
}