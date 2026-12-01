package ru.skillbox.socialnetwork.dto;

import lombok.Data;

@Data
public class ChangePasswordDto {

    private String newPassword1;
    private String newPassword2;
    private String oldPassword;
}
