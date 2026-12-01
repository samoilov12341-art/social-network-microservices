package com.socialnetwork.mc_account.repository;

import com.socialnetwork.mc_account.entity.Account;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AccountRepository extends JpaRepository<Account, UUID>, JpaSpecificationExecutor<Account> {

    Optional<Account> findByIdAndIsDeletedFalse(UUID id);

    Page<Account> findByIsDeletedFalse(Pageable pageable);

    List<Account> findByIdInAndIsDeletedFalse(List<UUID> ids);

    List<Account> findByCityIgnoreCaseAndIsDeletedFalse(String city);

    List<Account> findByBirthDateBetweenAndIsDeletedFalse(LocalDate birthDateFrom, LocalDate birthDateTo);

    List<Account> findByIsOnlineTrueAndIsDeletedFalse();

    @Query("""
    SELECT a.id
    from Account a
    where a.isDeleted = false
    """)
    List<UUID> findAllActiveIds();

    @Query("""
    SELECT a
    FROM Account a
    WHERE a.id = :userId
      AND a.isDeleted = true
    """)
    Optional<Account> isDeletedTrue(@Param("userId") UUID userId);
}