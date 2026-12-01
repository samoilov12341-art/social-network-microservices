package ru.skillbox.socialnetwork.mc_geo.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.PutBucketPolicyRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

@Component
@RequiredArgsConstructor
@Slf4j
public class S3BucketInitializer {

    private final S3Client s3Client;

    @Value("${app.storage.s3.bucketName}")
    private String bucketName;

    @PostConstruct
    public void init() {
        createBucketIfNotExists();
        configurePublicRead();
    }

    private void createBucketIfNotExists() {
        try {
            s3Client.headBucket(
                    HeadBucketRequest.builder()
                            .bucket(bucketName)
                            .build()
            );
            log.info("S3 bucket уже существует: {}", bucketName);
        } catch (S3Exception e) {
            if (e.statusCode() != 404) {
                throw e;
            }
            s3Client.createBucket(
                    CreateBucketRequest.builder()
                            .bucket(bucketName)
                            .build()
            );
            log.info("S3 bucket создан: {}", bucketName);
        }
    }

    private void configurePublicRead() {
        String policy = """
                {
                  "Version": "2012-10-17",
                  "Statement": [
                    {
                      "Effect": "Allow",
                      "Principal": "*",
                      "Action": "s3:GetObject",
                      "Resource": "arn:aws:s3:::%s/*"
                    }
                  ]
                }
                """.formatted(bucketName);
        s3Client.putBucketPolicy(
                PutBucketPolicyRequest.builder()
                        .bucket(bucketName)
                        .policy(policy)
                        .build()
        );
        log.info("S3 bucket настроен на публичное чтение: {}", bucketName);
    }


}
