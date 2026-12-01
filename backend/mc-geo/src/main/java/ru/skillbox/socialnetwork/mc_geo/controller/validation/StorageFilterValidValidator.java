package ru.skillbox.socialnetwork.mc_geo.controller.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.multipart.MultipartFile;

public class StorageFilterValidValidator implements ConstraintValidator<ValidImage, MultipartFile> {

    @Value("${app.storage.max-file-size-mb}")
    private int maxFileSizeMb;

    @Override
    public boolean isValid(MultipartFile multipartFile, ConstraintValidatorContext context) {
        context.disableDefaultConstraintViolation();

        if (multipartFile.isEmpty()) {
            context.buildConstraintViolationWithTemplate("Пустой файл")
                    .addConstraintViolation();

            return false;
        }

        String contentType = multipartFile.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            context.buildConstraintViolationWithTemplate("Доступны только фотографии. Тип: " + contentType)
                    .addConstraintViolation();

            return false;

        }

        if (multipartFile.getSize() > maxFileSizeMb * 1024 * 1024) {
            context.buildConstraintViolationWithTemplate("Файл слишком большой. Макс " + maxFileSizeMb
                            + "MB, получен: " + multipartFile.getSize() + "B")
                    .addConstraintViolation();

            return false;
        }

        return true;
    }
}
