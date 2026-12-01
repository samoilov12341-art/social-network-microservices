package com.socialnetwork.mc_account.service;

import com.socialnetwork.mc_account.dto.AccountSearchRequest;
import com.socialnetwork.mc_account.entity.Account;
import com.socialnetwork.mc_account.exception.*;
import com.socialnetwork.mc_account.kafka.producer.AccountProducerService;
import com.socialnetwork.mc_account.mapper.AccountMapper;
import com.socialnetwork.mc_account.repository.AccountRepository;
import com.socialnetwork.mc_account.security.SecurityUtils;
import com.socialnetwork.mc_account.specifications.AccountSpecifications;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.skillbox.socialnetwork.common.dto.AccountByFilterDto;
import ru.skillbox.socialnetwork.common.dto.AccountDto;
import ru.skillbox.socialnetwork.common.dto.AccountSearchDto;
import ru.skillbox.socialnetwork.common.dto.PageAccountDto;
import ru.skillbox.socialnetwork.common.kafka.UserChangeEvent;
import ru.skillbox.socialnetwork.common.kafka.UserRegisteredEvent;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AccountService {

    private static final int DEFAULT_PAGE_NUMBER = 0;
    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final long AGE_SHIFT_FOR_BIRTHDAY_BOUNDARY = 1L;

    private static final String ACCOUNT_DELETED_MESSAGE = "Your account has been deleted";
    private static final String ACCOUNT_BLOCKED_MESSAGE = "Account blocked: ";
    private static final String ACCOUNT_UNBLOCKED_MESSAGE = "Account unblocked: ";

    private final AccountRepository accountRepository;
    private final AccountMapper accountMapper;
    private final AccountProducerService accountProducerService;

    @Transactional(readOnly = true)
    public AccountDto getCurrentAccount() {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        Account account = getActiveAccountOrThrow(currentUserId);

        return accountMapper.toDto(account);
    }

    @Transactional
    public AccountDto updateCurrentAccount(AccountDto accountDto) {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        Account account = getActiveAccountOrThrow(currentUserId);

        updateAccountFields(account, accountDto);

        return accountMapper.toDto(account);
    }

    @Transactional
    public String deleteCurrentAccount() {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        Account account = getActiveAccountOrThrow(currentUserId);

        account.setIsDeleted(true);

        accountProducerService.sendUserDelete(currentUserId, account.getEmail());

        return ACCOUNT_DELETED_MESSAGE;
    }

    @Transactional
    public String blockAccountById(UUID id) {
        Account account = getActiveAccountOrThrow(id);
        account.setIsBlocked(true);

        return ACCOUNT_BLOCKED_MESSAGE + id;
    }

    @Transactional
    public String unblockAccountById(UUID id) {
        Account account = getActiveAccountOrThrow(id);
        account.setIsBlocked(false);

        return ACCOUNT_UNBLOCKED_MESSAGE + id;
    }

    @Transactional(readOnly = true)
    public PageAccountDto getAllAccounts(Integer pageNumber, Integer pageSize) {
        Pageable pageable = createPageRequest(pageNumber, pageSize);
        Page<Account> accountPage = accountRepository.findByIsDeletedFalse(pageable);

        return accountMapper.toPageAccountDto(accountPage);
    }

    @Transactional
    public AccountDto createAccount(AccountDto accountDto) {
        Account account = accountMapper.toEntity(accountDto);
        initializeNewAccount(account);

        Account savedAccount = accountRepository.save(account);
        return accountMapper.toDto(savedAccount);
    }

    @Transactional
    public void handleUserRegistered(UserRegisteredEvent event) {
        validateUserRegisteredEvent(event);

        if (accountRepository.existsById(event.userId())) {
            return;
        }

        Account account = createAccountFromUserRegisteredEvent(event);
        accountRepository.save(account);
    }

    @Transactional
    public void handleUserChanged(UserChangeEvent event) {
        validateUserChangeEvent(event);

        Account account = getActiveAccountOrThrow(event.userId());
        account.setEmail(event.email());

        accountRepository.save(account);
    }

    private void validateUserChangeEvent(UserChangeEvent event) {
        if (event == null || event.userId() == null || event.email() == null || event.email().isBlank()) {
            throw new BadRequest(CodeError.INVALID_USER_CHANGE);
        }
    }

    @Transactional(readOnly = true)
    public PageAccountDto searchAccountsByFilter(AccountByFilterDto filterDto) {
        int pageNumber = getPageNumber(filterDto);
        int pageSize = getPageSize(filterDto);

        Pageable pageable = createPageRequest(pageNumber, pageSize);
        Specification<Account> specification = createAccountSpecification(filterDto);

        Page<Account> accountPage = accountRepository.findAll(specification, pageable);
        return accountMapper.toPageAccountDto(accountPage);
    }

    @Transactional(readOnly = true)
    public List<AccountDto> getAccountsByIds(List<UUID> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }

        List<Account> accounts = accountRepository.findByIdInAndIsDeletedFalse(ids);
        return accountMapper.toDtoList(accounts);
    }

    @Transactional(readOnly = true)
    public PageAccountDto searchAccounts(AccountSearchRequest request, Pageable pageable) {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        if (request.getExcludedIds() == null) {
            request.setExcludedIds(new HashSet<>());
        }
        request.getExcludedIds().add(currentUserId);

        Specification<Account> specification = AccountSpecifications.build(request);
        Page<Account> accountPage = accountRepository.findAll(specification, pageable);

        return accountMapper.toPageAccountDto(accountPage);
    }

    @Transactional(readOnly = true)
    public List<AccountDto> getAccountsByCity(String city) {
        if (city == null || city.isBlank()) {
            return List.of();
        }

        List<Account> accounts = accountRepository.findByCityIgnoreCaseAndIsDeletedFalse(city.trim());
        return accountMapper.toDtoList(accounts);
    }

    @Transactional(readOnly = true)
    public List<AccountDto> getAccountsByAge(Integer ageFrom, Integer ageTo) {
        validateAgeRange(ageFrom, ageTo);

        LocalDate birthDateTo = LocalDate.now().minusYears(ageFrom);
        LocalDate birthDateFrom = LocalDate.now()
                .minusYears(ageTo + AGE_SHIFT_FOR_BIRTHDAY_BOUNDARY)
                .plusDays(AGE_SHIFT_FOR_BIRTHDAY_BOUNDARY);

        List<Account> accounts = accountRepository.findByBirthDateBetweenAndIsDeletedFalse(birthDateFrom, birthDateTo);
        return accountMapper.toDtoList(accounts);
    }

    @Transactional(readOnly = true)
    public List<AccountDto> getActiveAccounts() {
        List<Account> accounts = accountRepository.findByIsOnlineTrueAndIsDeletedFalse();
        return accountMapper.toDtoList(accounts);
    }

    @Transactional(readOnly = true)
    public List<UUID> getAccountIds() {
        return accountRepository.findAllActiveIds();
    }

    @Transactional(readOnly = true)
    public AccountDto getAccountById(UUID id) {
        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new NotFound(CodeError.ACCOUNT_NOT_FOUND));

        if (account.getIsDeleted()) {
            throw new Gone(CodeError.ACCOUNT_DELETED);
        }

        return accountMapper.toDto(account);
    }

    @Transactional(readOnly = true)
    public Boolean isDeletedByUserId(UUID userId) {
        Optional<Account> account = accountRepository.isDeletedTrue(userId);
        return account.isPresent() && !Boolean.FALSE.equals(account.get().getIsDeleted());
    }

    private Account getActiveAccountOrThrow(UUID id) {
        return accountRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new NotFound(CodeError.ACCOUNT_NOT_FOUND));
    }

    private void updateAccountFields(Account account, AccountDto accountDto) {
        account.setPhone(accountDto.getPhone());
        account.setPhoto(accountDto.getPhoto());
        account.setProfileCover(accountDto.getProfileCover());
        account.setAbout(accountDto.getAbout());
        account.setCity(accountDto.getCity());
        account.setCountry(accountDto.getCountry());
        account.setFirstName(accountDto.getFirstName());
        account.setLastName(accountDto.getLastName());
        account.setBirthDate(accountDto.getBirthDate());
        account.setPhotoName(accountDto.getPhotoName());
        account.setEmojiStatus(accountDto.getEmojiStatus());
    }

    private void initializeNewAccount(Account account) {
        LocalDateTime now = LocalDateTime.now();

        account.setRegDate(now);
        account.setCreatedOn(now);
        account.setLastOnlineTime(now);
        account.setIsOnline(false);
        account.setIsBlocked(false);
        account.setIsDeleted(false);
    }

    private void validateUserRegisteredEvent(UserRegisteredEvent event) {
        if (event == null || event.userId() == null) {
            throw new BadRequest(CodeError.INVALID_USER_REGISTERED);
        }
    }

    private Account createAccountFromUserRegisteredEvent(UserRegisteredEvent event) {
        Account account = new Account();
        account.setId(event.userId());
        account.setEmail(event.email());
        account.setFirstName(event.firstName());
        account.setLastName(event.lastName());

        initializeNewAccount(account);

        return account;
    }

    private Specification<Account> createAccountSpecification(AccountByFilterDto filterDto) {
        AccountSearchDto search = filterDto == null ? null : filterDto.getAccountSearchDto();

        if (search == null) {
            return Specification.where(AccountSpecifications.hasDeletedStatus(false));
        }

        Specification<Account> specification = Specification
                .where(AccountSpecifications.idsIn(search.getIds()))
                .and(AccountSpecifications.authorContains(search.getAuthor()))
                .and(AccountSpecifications.firstNameContains(search.getFirstName()))
                .and(AccountSpecifications.lastNameContains(search.getLastName()))
                .and(AccountSpecifications.cityContains(search.getCity()))
                .and(AccountSpecifications.countryContains(search.getCountry()))
                .and(AccountSpecifications.hasBlockedStatus(search.getIsBlocked()))
                .and(AccountSpecifications.birthDateFrom(search.getBirthDateFrom()))
                .and(AccountSpecifications.birthDateTo(search.getBirthDateTo()))
                .and(AccountSpecifications.ageFrom(search.getAgeFrom()))
                .and(AccountSpecifications.ageTo(search.getAgeTo()));

        Boolean isDeleted = search.getIsDeleted();
        return specification.and(AccountSpecifications.hasDeletedStatus(isDeleted != null ? isDeleted : false));
    }

    private Pageable createPageRequest(Integer pageNumber, Integer pageSize) {
        int safePageNumber = pageNumber == null ? DEFAULT_PAGE_NUMBER : pageNumber;
        int safePageSize = pageSize == null ? DEFAULT_PAGE_SIZE : pageSize;

        return PageRequest.of(safePageNumber, safePageSize);
    }

    private int getPageNumber(AccountByFilterDto filterDto) {
        return filterDto == null || filterDto.getPageNumber() == null
                ? DEFAULT_PAGE_NUMBER
                : filterDto.getPageNumber();
    }

    private int getPageSize(AccountByFilterDto filterDto) {
        return filterDto == null || filterDto.getPageSize() == null
                ? DEFAULT_PAGE_SIZE
                : filterDto.getPageSize();
    }

    private void validateAgeRange(Integer ageFrom, Integer ageTo) {
        if (ageFrom == null || ageTo == null || ageFrom < 0 || ageTo < 0 || ageFrom > ageTo) {
            throw new BadRequest(CodeError.INVALID_AGE_RANGE);
        }
    }
}