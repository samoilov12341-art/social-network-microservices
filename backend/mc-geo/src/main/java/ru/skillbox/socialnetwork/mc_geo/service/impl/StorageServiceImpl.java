package ru.skillbox.socialnetwork.mc_geo.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import ru.skillbox.socialnetwork.common.dto.ImageFileDto;
import ru.skillbox.socialnetwork.mc_geo.client.UploadImageClient;
import ru.skillbox.socialnetwork.mc_geo.model.ImageFile;
import ru.skillbox.socialnetwork.mc_geo.service.StorageService;

import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class StorageServiceImpl implements StorageService {

    @Value("${app.storage.s3.public-url}")
    private String publicUrl;

    private final UploadImageClient imageClient;

    private final CacheManager cacheManager;

    @Override
            @Cacheable(cacheNames = "images",
            key = "#file.originalFilename + '_' + #file.size")
    public ImageFileDto createImage(MultipartFile file) {
        ImageFile imageFile = multipartFileToImageFile(file);
        String key = generateKey(file.getOriginalFilename());
        imageClient.uploadFile(imageFile, key);
        return linkToImageFileDto(String.join("/", publicUrl, key));
    }

    @Override
    public void deleteByLink(String linkToDelete) {
        String key = linkToDelete.substring(linkToDelete.indexOf("photos/"));
        ImageFile imageFile = imageClient.downloadFile(key);

        imageClient.deleteFile(key);

        evictImageCache(getCacheKey(imageFile));
    }

    private String getCacheKey(ImageFile imageFile) {
        String path = imageFile.getFileName();
        String fileName = path.substring(path.lastIndexOf("/") + 1);
        return fileName + "_" + imageFile.getSize();
    }

    private void evictImageCache(String cacheKey) {
        Cache imageCache = cacheManager.getCache("images");
        if (imageCache != null) {
            imageCache.evict(cacheKey);
            log.info("Очищен imageCache для ключа: {}", cacheKey);
        }
    }

    private ImageFile multipartFileToImageFile(MultipartFile file) {
        byte[] fileBytes;
        try {
            fileBytes = file.getBytes();
        } catch (Exception ex) {
            throw new IllegalArgumentException("Ошибка чтения изображения " + ex.getMessage());
        }

        return ImageFile.builder()
                .bytes(fileBytes)
                .contentType(file.getContentType())
                .fileName(file.getOriginalFilename())
                .size(file.getSize())
                .build();
    }

    private ImageFileDto linkToImageFileDto(String link) {
        ImageFileDto imageFileDto = new ImageFileDto();
        imageFileDto.setFileName(link);
        return imageFileDto;
    }

    private String generateKey(String fileName) {
        UUID uuid = UUID.randomUUID();
        return "photos/" + uuid + "/" + fileName;
    }
}
