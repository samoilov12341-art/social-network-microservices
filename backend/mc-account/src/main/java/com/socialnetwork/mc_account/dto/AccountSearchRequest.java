package com.socialnetwork.mc_account.dto;

import lombok.Data;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Data
public class AccountSearchRequest {

    private List<UUID> ids;
    private Set<UUID> excludedIds;
    private String author;
    private String firstName;
    private String lastName;
    private String city;
    private String country;
    private LocalDate birthDateFrom;
    private LocalDate birthDateTo;
    private Boolean isBlocked;
    private Boolean isDeleted;
    private Integer ageTo;
    private Integer ageFrom;
}