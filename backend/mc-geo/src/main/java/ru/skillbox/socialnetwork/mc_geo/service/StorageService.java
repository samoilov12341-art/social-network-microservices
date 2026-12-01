package ru.skillbox.socialnetwork.mc_geo.service;

import org.springframework.web.multipart.MultipartFile;
import ru.skillbox.socialnetwork.common.dto.ImageFileDto;

public interface StorageService {

    ImageFileDto createImage(MultipartFile file);

    void deleteByLink(String linkToDelete);
}
