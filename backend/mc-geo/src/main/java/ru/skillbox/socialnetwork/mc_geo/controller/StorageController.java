package ru.skillbox.socialnetwork.mc_geo.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import ru.skillbox.socialnetwork.common.dto.ImageFileDto;
import ru.skillbox.socialnetwork.mc_geo.controller.validation.ValidImage;
import ru.skillbox.socialnetwork.mc_geo.service.StorageService;

@RestController
@RequestMapping("/api/v1/storage")
@RequiredArgsConstructor
@Validated
@Slf4j
public class StorageController {

    private final StorageService storageService;

    @PostMapping(value = "", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Сохранение изображения в s3", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ImageFileDto> saveUserImage(
            @RequestPart("file")
            @NotNull(message = "File cannot be null")
            @ValidImage
            MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED).body(storageService.createImage(file));
    }

    @GetMapping("/deleteByLink")
    @Operation(summary = "Удаление изображения из s3 по ссылке", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Void> deleteByLink(
            @RequestParam("linkToDelete")
            @NotNull(message = "Link to delete cannot be null")
            @NotBlank(message = "Link to delete cannot be blank")
            @Pattern(regexp = "^(http|https)://.*/photos/.*", message = "Link must be a valid URL")
            String linkToDelete) {
        storageService.deleteByLink(linkToDelete);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }
}
