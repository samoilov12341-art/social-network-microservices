package com.socialnetwork.mc_account.mapper;

import com.socialnetwork.mc_account.entity.Account;
import org.springframework.data.domain.Page;
import ru.skillbox.socialnetwork.common.dto.AccountDto;
import ru.skillbox.socialnetwork.common.dto.PageAccountDto;

import java.util.List;

public interface AccountMapper {

    AccountDto toDto(Account account);

    Account toEntity(AccountDto dto);

    List<AccountDto> toDtoList(List<Account> accounts);

    PageAccountDto toPageAccountDto(Page<Account> accountPage);
}