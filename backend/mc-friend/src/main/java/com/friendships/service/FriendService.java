package com.friendships.service;

import com.friendships.client.AccountFeignClient;
import com.friendships.dto.AccountSearchRequest;
import com.friendships.dto.MutualFriendsCount;
import com.friendships.dto.WeightedCandidate;
import com.friendships.entity.FriendShip;
import com.friendships.exception.BadRequest;
import com.friendships.kafka.producer.KafkaProducerService;
import com.friendships.mapper.FriendMapper;
import com.friendships.repository.FriendRepository;
import com.friendships.security.SecurityUtils;
import com.friendships.specifications.FriendSpecification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.skillbox.socialnetwork.common.dto.*;
import ru.skillbox.socialnetwork.common.kafka.FriendEvent;
import ru.skillbox.socialnetwork.common.kafka.UserDeletedEvent;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;
import ru.skillbox.socialnetwork.common.kafka.enums.FriendEventType;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class FriendService {

    private final FriendMapper friendMapper;
    private final FriendRepository friendRepository;
    private final AccountFeignClient accountFeignClient;
    private final KafkaProducerService producerService;

    public PageFriendDto findAllPersonsByFilter(
            AccountSearchRequest request,
            Pageable pageable,
            FriendDto.StatusCodeEnum status) {

        UUID currentUserId = SecurityUtils.getCurrentUserId();

        Specification<FriendShip> specification = FriendSpecification.build(currentUserId ,request.getIds(), status);
        List<FriendShip> allFriends = friendRepository.findAll(specification);

        if (allFriends.isEmpty()) {
            return friendMapper.toEmptyPageFriendDto(pageable);
        }
        List<UUID> dstPersonIds = allFriends
                .stream()
                .map(FriendShip::getDstPersonId)
                .toList();
        request.setIds(dstPersonIds);

        PageAccountDto pageAccountDto = accountFeignClient.getAccountsByFilter(request, pageable);
        Map<UUID, AccountDto> accountDtoMap = pageAccountDto.getContent() == null
                ? Map.of()
                : pageAccountDto.getContent().stream()
                .collect(Collectors.toMap(AccountDto::getId, account -> account));
        List<FriendShip> friends = accountDtoMap.isEmpty()
                ? List.of()
                : allFriends.stream()
                .filter(friendShip -> accountDtoMap.containsKey(friendShip.getDstPersonId()))
                .toList();

        return friendMapper.toPageFriendDto(friends, pageAccountDto);
    }

    @Transactional(readOnly = true)
    public FriendDto.StatusCodeEnum findFriendShipsById(UUID userId) {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        Optional<FriendShip> currentFriendShip = friendRepository.findCurrentFriendShips(currentUserId, userId);
        if (currentFriendShip.isEmpty()) {
            return FriendDto.StatusCodeEnum.NONE;
        }

        return currentFriendShip.get().getStatusCode();
    }

    @Transactional(readOnly = true)
    public Set<UUID> findIdsBlockedMe() {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        return friendRepository.findUsersWhoBlockedMe(currentUserId);
    }

    /*public AccountDto findByIdResponse(UUID accountId) {
        return null;
    }*/

    public PageRecommendationFriendsDto getRecommendationFriends(Pageable pageable) {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        AccountDto currentUserDto = accountFeignClient.getAccountById(currentUserId);

        Set<UUID> excludedIds = new HashSet<>();
        excludedIds.add(currentUserId);
        excludedIds.addAll(friendRepository.findExcludedUserIds(currentUserId));
        excludedIds.addAll(friendRepository.findUsersWhoBlockedMe(currentUserId));

        List<UUID> friendsIds = friendRepository.findAllFriendsIds(currentUserId);
        Map<UUID, Long> mutualFriends = friendsIds.isEmpty() ? Map.of() : friendRepository.findFriendsOfFriendsWithCount(
                        friendsIds,
                        currentUserId,
                        excludedIds)
                .stream()
                .collect(Collectors.toMap(
                        MutualFriendsCount::getUserId,
                        MutualFriendsCount::getCount));
        List<AccountDto> candidatesAccounts = mutualFriends.isEmpty() ? List.of() : accountFeignClient
                .getAccountsIds(new ArrayList<>(mutualFriends.keySet()));

        Set<UUID> candidatesIds = new HashSet<>(mutualFriends.keySet());
        List<AccountDto> allCandidates = new ArrayList<>(candidatesAccounts);

        if (allCandidates.size() < pageable.getPageSize()) {
            AccountSearchRequest request = new AccountSearchRequest();
            if (currentUserDto.getBirthDate() != null) {
                int ageCurrentUser = (int) ChronoUnit.YEARS.between(currentUserDto.getBirthDate(), LocalDate.now());
                request.setAgeTo(ageCurrentUser + 5);
                request.setAgeFrom(ageCurrentUser - 5);
            }
            request.setIsDeleted(false);
            request.setExcludedIds(excludedIds);
            request.setCity(currentUserDto.getCity());

            Pageable candidatePageable = PageRequest.of(
                    0,
                    100,
                    Sort.by(Sort.Direction.DESC, "lastOnlineTime"));

            PageAccountDto pageAccountDto = accountFeignClient.getAccountsByFilter(request, candidatePageable);
            if (pageAccountDto.getContent() != null && !pageAccountDto.getContent().isEmpty()) {
                pageAccountDto.getContent().forEach(accountDto -> {
                    if (currentUserId.equals(accountDto.getId())) {
                        return;
                    }
                    if (candidatesIds.add(accountDto.getId())) {
                        allCandidates.add(accountDto);
                    }
                });
            }
        }

        if (allCandidates.size() < pageable.getPageSize()) {
            AccountSearchRequest request = new AccountSearchRequest();
            request.setExcludedIds(excludedIds);
            request.setIsDeleted(false);
            Pageable candidatePageable = PageRequest.of(
                    0,
                    100,
                    Sort.by(Sort.Direction.DESC, "lastOnlineTime"));

            PageAccountDto pageAccountDto = accountFeignClient.getAccountsByFilter(request, candidatePageable);
            if (pageAccountDto.getContent() != null && !pageAccountDto.getContent().isEmpty()) {
                pageAccountDto.getContent().forEach(accountDto -> {
                    if (currentUserId.equals(accountDto.getId())) {
                        return;
                    }
                    if (candidatesIds.add(accountDto.getId())) {
                        allCandidates.add(accountDto);
                    }
                });
            }
        }

        List<WeightedCandidate> allCandidatesWithWeight = allCandidates
                .stream()
                .map(account -> new WeightedCandidate(
                        account,
                        calculateWeight(account, mutualFriends)))
                .toList();
        List<WeightedCandidate> sortedCandidates = allCandidatesWithWeight
                .stream()
                .sorted(Comparator.comparingInt(WeightedCandidate::weight).reversed())
                .toList();

        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), sortedCandidates.size());
        List<WeightedCandidate> page = start >= sortedCandidates.size()
                ? List.of()
                : sortedCandidates.subList(start, end);

        return friendMapper.toPageRecommendationDto(page, sortedCandidates.size(), pageable);
    }

    public List<UUID> getFriends() {
        UUID currentIds = SecurityUtils.getCurrentUserId();
        return friendRepository.findAllFriendsIds(currentIds);
    }

    public List<UUID> getAllFriendIdsByUserId(UUID userId) {
        return friendRepository.findAllFriendsIds(userId);
    }

    public Integer getCountAllFriends() {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        return Math.toIntExact(friendRepository.getCountAllFriends(currentUserId));
    }

    @Transactional
    public Message friendRequest(UUID userId) {
        if (checkCurrentBlocked(userId)) {
            throw new BadRequest(CodeError.YOU_BLOCKED_BY_USER);
        }

        UUID currentUserId = SecurityUtils.getCurrentUserId();
        Optional<FriendShip> currentFriendShip = friendRepository.findCurrentFriendShips(currentUserId, userId);
        Optional<FriendShip> userFriendShip = friendRepository.findCurrentFriendShips(userId, currentUserId);

        if (currentFriendShip.isPresent() || userFriendShip.isPresent()) {
            throw new BadRequest(CodeError.NOT_POSSIBLE_FRIEND_REQUEST);
        }

        FriendShip newCurrentFriendShip = new FriendShip();
        newCurrentFriendShip.setSrcPersonId(currentUserId);
        newCurrentFriendShip.setDstPersonId(userId);
        newCurrentFriendShip.setStatusCode(FriendDto.StatusCodeEnum.REQUEST_TO);

        FriendShip newUserFriendShip = new FriendShip();
        newUserFriendShip.setSrcPersonId(userId);
        newUserFriendShip.setDstPersonId(currentUserId);
        newUserFriendShip.setStatusCode(FriendDto.StatusCodeEnum.REQUEST_FROM);

        friendRepository.save(newCurrentFriendShip);
        friendRepository.save(newUserFriendShip);

        producerService.sendFriendEvent(createEvent(userId, FriendEventType.REQUEST_SENT));

        return createMessage("Заявка в друзья отправлена");
    }

    public List<UUID> getBlockedFriends() {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        return friendRepository.findAllBlockedUsers(currentUserId);
    }

    @Transactional
    public Message deleteFriendById(UUID userId, FriendEventType type) {
        if (!isDeletedEvent(type)) {
            throw new RuntimeException("Недопустимый тип удаления");
        }
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        int deleted = friendRepository.deleteFriendShips(currentUserId, userId);

        if (deleted == 0) {
            throw new BadRequest(CodeError.NOT_CONNECTION_USER);
        }

        producerService.sendFriendEvent(createEvent(userId, type));

        return createMessage("Пользователь успешно удален");
    }

    @Transactional
    public void deleteForEveryone(UUID userId) {
        friendRepository.deleteShipsForEveryone(userId);
    }

    @Transactional
    public Message approve(UUID userId) {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        Optional<FriendShip> currentFriendShip = friendRepository.findCurrentFriendShips(currentUserId, userId);
        Optional<FriendShip> userFriendShip = friendRepository.findCurrentFriendShips(userId, currentUserId);

        if (currentFriendShip.isPresent()
                && userFriendShip.isPresent()
                && currentFriendShip.get().getStatusCode() == FriendDto.StatusCodeEnum.REQUEST_FROM
                && userFriendShip.get().getStatusCode() == FriendDto.StatusCodeEnum.REQUEST_TO) {
            currentFriendShip.get().setStatusCode(FriendDto.StatusCodeEnum.FRIEND);
            userFriendShip.get().setStatusCode(FriendDto.StatusCodeEnum.FRIEND);

            producerService.sendFriendEvent(createEvent(userId, FriendEventType.REQUEST_APPROVED));

            return createMessage("Запрос в друзья успешно принят");
        }
        throw new BadRequest(CodeError.NOT_POSSIBLE_ACCEPT_REQUEST);
    }

    @Transactional
    public Message block(UUID userId) {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        Optional<FriendShip> currentFriendShip = friendRepository.findCurrentFriendShips(currentUserId, userId);
        Optional<FriendShip> userFriendShip = friendRepository.findCurrentFriendShips(userId, currentUserId);

        if (currentFriendShip.isPresent() && currentFriendShip.get().getStatusCode() == FriendDto.StatusCodeEnum.BLOCKED) {
            throw new BadRequest(CodeError.USER_ALREADY_BLOCKED);
        }

        if (currentFriendShip.isPresent()) {
            currentFriendShip.get().setStatusCode(FriendDto.StatusCodeEnum.BLOCKED);
        } else {
            FriendShip newCurrentFriendShip = new FriendShip();
            newCurrentFriendShip.setSrcPersonId(currentUserId);
            newCurrentFriendShip.setDstPersonId(userId);
            newCurrentFriendShip.setStatusCode(FriendDto.StatusCodeEnum.BLOCKED);
            friendRepository.save(newCurrentFriendShip);
        }
        userFriendShip.ifPresent(friendShip -> {
            if (friendShip.getStatusCode() != FriendDto.StatusCodeEnum.BLOCKED) {
                friendRepository.delete(friendShip);
            }
        });

        producerService.sendFriendEvent(createEvent(userId, FriendEventType.BLOCKED));

        return createMessage("Пользователь успешно заблокирован");
    }

    @Transactional
    public Message unblock(UUID userId) {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        Optional<FriendShip> currentFriendShip = friendRepository.findCurrentFriendShips(currentUserId, userId);

        if (currentFriendShip.isEmpty() || currentFriendShip.get().getStatusCode() != FriendDto.StatusCodeEnum.BLOCKED) {
            throw new BadRequest(CodeError.NOT_POSSIBLE_UNBLOCK_USER);
        }
        friendRepository.delete(currentFriendShip.get());

        producerService.sendFriendEvent(createEvent(userId, FriendEventType.UNBLOCKED));

        return createMessage("Пользователь успешно разблокирован");
    }

    @Transactional
    public Message subscribe(UUID userId) {
        if (checkCurrentBlocked(userId)) {
            throw new BadRequest(CodeError.YOU_BLOCKED_BY_USER);
        }

        UUID currentUserId = SecurityUtils.getCurrentUserId();
        Optional<FriendShip> currentFriendShip = friendRepository.findCurrentFriendShips(currentUserId, userId);
        Optional<FriendShip> userFriendShip = friendRepository.findCurrentFriendShips(userId, currentUserId);
        if (currentFriendShip.isPresent() && userFriendShip.isPresent()) {
            throw new BadRequest(CodeError.NOT_POSSIBLE_SUBSCRIBE_USER);
        }

        FriendShip newCurrentFriendShip = new FriendShip();
        newCurrentFriendShip.setSrcPersonId(currentUserId);
        newCurrentFriendShip.setDstPersonId(userId);
        newCurrentFriendShip.setStatusCode(FriendDto.StatusCodeEnum.WATCHING);
        friendRepository.save(newCurrentFriendShip);

        FriendShip newUserFriendShip = new FriendShip();
        newUserFriendShip.setSrcPersonId(userId);
        newUserFriendShip.setDstPersonId(currentUserId);
        newUserFriendShip.setStatusCode(FriendDto.StatusCodeEnum.SUBSCRIBED);
        friendRepository.save(newUserFriendShip);

        producerService.sendFriendEvent(createEvent(userId, FriendEventType.SUBSCRIBED));

        return createMessage("Подписка успешно оформлена");
    }

    @Transactional(readOnly = true)
    public CheckBlockedDto checkBlocked(UUID userId) {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        Optional<FriendShip> currentIsBlocked = friendRepository.findCurrentFriendShips(userId, currentUserId);
        Optional<FriendShip> userIsBlocked = friendRepository.findCurrentFriendShips(currentUserId, userId);

        CheckBlockedDto dto = new CheckBlockedDto();
        dto.setUser(false);
        dto.setCurrentUser(false);

        if (userIsBlocked.isPresent() && userIsBlocked.get().getStatusCode() == FriendDto.StatusCodeEnum.BLOCKED) {
            dto.setCurrentUser(true);
        }
        if (currentIsBlocked.isPresent() && currentIsBlocked.get().getStatusCode() == FriendDto.StatusCodeEnum.BLOCKED) {
            dto.setUser(true);
        }

        return dto;
    }

    private boolean checkCurrentBlocked(UUID userId) {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        Optional<FriendShip> userFriendShip = friendRepository.findCurrentFriendShips(userId, currentUserId);

        return userFriendShip.isPresent() && userFriendShip.get().getStatusCode() == FriendDto.StatusCodeEnum.BLOCKED;
    }

    private FriendEvent createEvent(UUID userId, FriendEventType type) {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        return new FriendEvent(
                UUID.randomUUID(),
                currentUserId,
                userId,
                type,
                LocalDateTime.now());
    }

    private Boolean isDeletedEvent(FriendEventType type) {
        return type == FriendEventType.FRIEND_DELETED
                || type == FriendEventType.REQUEST_CANCELLED
                || type == FriendEventType.UNSUBSCRIBED;
    }

    public Message createMessage(String report) {
        Message message = new Message();
        message.setReport(report);
        return message;
    }

    public Integer calculateWeight(AccountDto candidate, Map<UUID, Long> mutualFriends) {
        int weight = 0;

        Long mutualFriend = mutualFriends.get(candidate.getId());
        if (mutualFriend != null) {
            weight += mutualFriend.intValue() * 50;
        }
        if (Boolean.TRUE.equals(candidate.getIsOnline())) {
            weight += 20;
        }
        if (Boolean.FALSE.equals(candidate.getIsOnline()) && candidate.getLastOnlineTime() != null) {
            long lastOnline = ChronoUnit.DAYS.between(
                    candidate.getLastOnlineTime().toLocalDate(),
                    LocalDate.now());
            if (lastOnline <= 2) {
                weight += 10;
            }
        }

        return weight;
    }
}
