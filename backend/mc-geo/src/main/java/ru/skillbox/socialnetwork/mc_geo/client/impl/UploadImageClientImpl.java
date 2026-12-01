package ru.skillbox.socialnetwork.mc_geo.client.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.coobird.thumbnailator.Thumbnails;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import ru.skillbox.socialnetwork.mc_geo.client.UploadImageClient;
import ru.skillbox.socialnetwork.mc_geo.model.ImageFile;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

@Service
@Slf4j
@RequiredArgsConstructor
public class UploadImageClientImpl implements UploadImageClient {

    @Value("${app.storage.s3.bucketName}")
    private String bucketName;

    private final S3Client s3Client;

    public void uploadFile(ImageFile imageFile, String key) {
        try {
            byte[] bytesToUpload = (imageFile.getSize() > 1024 * 1024)
                    ? optimizeImage(imageFile.getBytes())
                    : imageFile.getBytes();

            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .contentType(imageFile.getContentType())
                    .build();

            s3Client.putObject(putObjectRequest, RequestBody.fromBytes(bytesToUpload));
            log.info("Фото загружено, путь: {}, размер: {}", key, bytesToUpload.length);
        } catch (Exception ex) {
            log.warn("Не удалось загрузить файл S3 ", ex);
        }
    }

    public ImageFile downloadFile(String key) {
        try {
            GetObjectRequest objectRequest = GetObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .build();

            ResponseBytes<GetObjectResponse> objectBytes = s3Client.getObjectAsBytes(objectRequest);
            byte[] fileBytes = objectBytes.asByteArray();
            GetObjectResponse response = objectBytes.response();

            return ImageFile.builder()
                    .fileName(key)
                    .bytes(fileBytes)
                    .contentType(response.contentType())
                    .size(response.contentLength())
                    .build();
        } catch (Exception ex) {
            throw new IllegalArgumentException("Не удалось загрузить по ключу " + key + ex.getMessage());
        }
    }


    public void deleteFile(String key) {
        DeleteObjectRequest deleteObjectRequest = DeleteObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .build();

        s3Client.deleteObject(deleteObjectRequest);
        log.info("Файл удален, путь: " + key);
    }

    private byte[] optimizeImage(byte[] imageBytes) {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

        try {
            Thumbnails.of(new ByteArrayInputStream(imageBytes))
                    .size(1920, 1080)
                    .outputFormat("jpg")
                    .outputQuality(0.8)
                    .toOutputStream(outputStream);

            log.info("Оптимизация изображения, размер " + outputStream.toByteArray().length);
            return outputStream.toByteArray();
        } catch (Exception ex) {
            log.warn("Ошибка оптимизации изображения, используется оригинал {}", ex.getMessage(), ex);

            return imageBytes;
        }
    }
}
