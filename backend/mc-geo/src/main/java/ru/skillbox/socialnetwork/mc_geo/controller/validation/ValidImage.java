package ru.skillbox.socialnetwork.mc_geo.controller.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

@Documented
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = StorageFilterValidValidator.class)
public @interface ValidImage {

    String message() default "Ошибка файла загрузки фотографии";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
