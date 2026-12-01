package ru.skillbox.socialnetwork.mc_geo.client;

import ru.skillbox.socialnetwork.mc_geo.model.ImageFile;

public interface UploadImageClient {

    void uploadFile(ImageFile imageFile, String key);

    ImageFile downloadFile(String key);

    void deleteFile(String key);
}
