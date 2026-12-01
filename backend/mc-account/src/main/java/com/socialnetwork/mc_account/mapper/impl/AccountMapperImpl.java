package com.socialnetwork.mc_account.mapper.impl;

import com.socialnetwork.mc_account.entity.Account;
import com.socialnetwork.mc_account.mapper.AccountMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import ru.skillbox.socialnetwork.common.dto.AccountDto;
import ru.skillbox.socialnetwork.common.dto.PageAccountDto;
import ru.skillbox.socialnetwork.common.dto.PageableObject;
import ru.skillbox.socialnetwork.common.dto.SortObject;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

@Component
public class AccountMapperImpl implements AccountMapper {


    @Override
    public AccountDto toDto(Account account) {
        AccountDto accountDto = new AccountDto();

        accountDto.setId(account.getId());
        accountDto.setAbout(account.getAbout());
        accountDto.setBirthDate(account.getBirthDate());
        accountDto.setCity(account.getCity());
        accountDto.setCountry(account.getCountry());
        accountDto.setCreatedOn(account.getCreatedOn().atOffset(ZoneOffset.ofHours(3)));
        accountDto.setEmail(account.getEmail());
        accountDto.setEmojiStatus(account.getEmojiStatus());
        accountDto.setFirstName(account.getFirstName());
        accountDto.setIsBlocked(account.getIsBlocked());
        accountDto.setIsDeleted(account.getIsDeleted());
        accountDto.setIsOnline(account.getIsOnline());
        accountDto.setLastName(account.getLastName());
        accountDto.setLastOnlineTime(account.getLastOnlineTime().atOffset(ZoneOffset.ofHours(3)));
        accountDto.setPhone(account.getPhone());
        accountDto.setPhoto(account.getPhoto());
        accountDto.setProfileCover(account.getProfileCover());
        accountDto.setPhotoName(account.getPhotoName());
        accountDto.setRegDate(account.getRegDate().atOffset(ZoneOffset.ofHours(3)));

        accountDto.setUpdatedOn(
                account.getUpdatedOn() != null
                        ? account.getUpdatedOn().atOffset(ZoneOffset.ofHours(3))
                        : null
        );

        return accountDto;
    }

    @Override
    public Account toEntity(AccountDto dto) {
        Account account = new Account();
        account.setId(dto.getId());
        account.setAbout(dto.getAbout());
        account.setBirthDate(dto.getBirthDate());
        account.setCity(dto.getCity());
        account.setCountry(dto.getCountry());
        account.setCreatedOn(LocalDateTime.from(dto.getCreatedOn()));
        account.setEmail(dto.getEmail());
        account.setEmojiStatus(dto.getEmojiStatus());
        account.setFirstName(dto.getFirstName());
        account.setIsBlocked(dto.getIsBlocked());
        account.setIsDeleted(dto.getIsDeleted());
        account.setIsOnline(dto.getIsOnline());
        account.setLastName(dto.getLastName());
        account.setLastOnlineTime(LocalDateTime.from(dto.getLastOnlineTime()));
        account.setPhone(dto.getPhone());
        account.setPhoto(dto.getPhoto());
        account.setProfileCover(dto.getProfileCover());
        account.setPhotoName(dto.getPhotoName());
        account.setRegDate(LocalDateTime.from(dto.getRegDate()));

        if (dto.getUpdatedOn() != null) {
            account.setUpdatedOn(LocalDateTime.from(dto.getUpdatedOn()));
        }
        return account;
    }

    @Override
    public List<AccountDto> toDtoList(List<Account> accounts) {
        List<AccountDto> dtos = new ArrayList<>();
        accounts.forEach(account -> dtos.add(toDto(account)));

        return dtos;
    }

    @Override
    public PageAccountDto toPageAccountDto(Page<Account> accountPage) {
        PageAccountDto pageDto = new PageAccountDto();
        PageableObject pageableObject = toPageableObject(accountPage.getPageable());

        pageDto.setContent(toDtoList(accountPage.getContent()));
        pageDto.setTotalElements(accountPage.getTotalElements());
        pageDto.setTotalPages(accountPage.getTotalPages());
        pageDto.setFirst(accountPage.isFirst());
        pageDto.setLast(accountPage.isLast());
        pageDto.setNumber(accountPage.getNumber());
        pageDto.setSize(accountPage.getSize());
        pageDto.setSort(pageableObject.getSort());
        pageDto.setNumberOfElements(accountPage.getNumberOfElements());
        pageDto.setPageable(pageableObject);
        pageDto.setEmpty(accountPage.getContent().isEmpty());

        return pageDto;
    }

    private PageableObject toPageableObject(Pageable pageable) {
        Sort sort = pageable.getSort();

        SortObject sortObject = new SortObject();
        sortObject.setEmpty(sort.isEmpty());
        sortObject.setSorted(sort.isSorted());
        sortObject.setUnsorted(sort.isUnsorted());

        PageableObject pageableObject = new PageableObject();
        pageableObject.setOffset(pageable.getOffset());
        pageableObject.setSort(sortObject);
        pageableObject.setPageSize(pageable.getPageSize());
        pageableObject.setPaged(pageable.isPaged());
        pageableObject.setPageNumber(pageable.getPageNumber());
        pageableObject.setUnpaged(pageable.isUnpaged());

        return pageableObject;
    }
}
