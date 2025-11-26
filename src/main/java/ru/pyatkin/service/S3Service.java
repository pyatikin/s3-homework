package ru.pyatkin.service;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import ru.pyatkin.model.FileMetadata;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class S3Service {

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;

    @Value("${s3.bucket-name}")
    private String bucketName;

    @PostConstruct
    public void init() {
        createBucketIfNotExists();
    }

    private void createBucketIfNotExists() {
        try {
            s3Client.headBucket(HeadBucketRequest.builder().bucket(bucketName).build());
            log.info("Bucket {} already exists", bucketName);
        } catch (NoSuchBucketException e) {
            s3Client.createBucket(CreateBucketRequest.builder().bucket(bucketName).build());
            log.info("Bucket {} created", bucketName);
        }
    }

    public FileMetadata uploadFile(String apiKey, MultipartFile file) throws IOException {
        String fileId = UUID.randomUUID().toString();
        String s3Key = buildS3Key(apiKey, fileId);

        Map<String, String> metadata = new HashMap<>();
        metadata.put("owner", apiKey);
        metadata.put("original-filename", file.getOriginalFilename());
        metadata.put("uploaded-at", Instant.now().toString());

        PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(s3Key)
                .contentType(file.getContentType())
                .metadata(metadata)
                .build();

        s3Client.putObject(putObjectRequest, RequestBody.fromInputStream(file.getInputStream(), file.getSize()));

        return FileMetadata.builder()
                .fileId(fileId)
                .owner(apiKey)
                .originalFilename(file.getOriginalFilename())
                .size(file.getSize())
                .contentType(file.getContentType())
                .uploadedAt(Instant.now())
                .s3Key(s3Key)
                .build();
    }

    public List<FileMetadata> listUserFiles(String apiKey) {
        String prefix = "files/" + apiKey + "/";

        ListObjectsV2Request listRequest = ListObjectsV2Request.builder()
                .bucket(bucketName)
                .prefix(prefix)
                .build();

        ListObjectsV2Response listResponse = s3Client.listObjectsV2(listRequest);

        return listResponse.contents().stream()
                .map(s3Object -> {
                    HeadObjectResponse headResponse = s3Client.headObject(
                            HeadObjectRequest.builder()
                                    .bucket(bucketName)
                                    .key(s3Object.key())
                                    .build()
                    );

                    String fileId = extractFileIdFromKey(s3Object.key());
                    return FileMetadata.builder()
                            .fileId(fileId)
                            .owner(apiKey)
                            .originalFilename(headResponse.metadata().get("original-filename"))
                            .size(s3Object.size())
                            .contentType(headResponse.contentType())
                            .uploadedAt(headResponse.metadata().containsKey("uploaded-at")
                                    ? Instant.parse(headResponse.metadata().get("uploaded-at"))
                                    : s3Object.lastModified())
                            .s3Key(s3Object.key())
                            .build();
                })
                .collect(Collectors.toList());
    }

    public Optional<FileMetadata> getFileMetadata(String fileId) {
        try {
            ListObjectsV2Request listRequest = ListObjectsV2Request.builder()
                    .bucket(bucketName)
                    .prefix("files/")
                    .build();

            ListObjectsV2Response listResponse = s3Client.listObjectsV2(listRequest);

            return listResponse.contents().stream()
                    .filter(s3Object -> s3Object.key().endsWith("/" + fileId))
                    .findFirst()
                    .map(s3Object -> {
                        HeadObjectResponse headResponse = s3Client.headObject(
                                HeadObjectRequest.builder()
                                        .bucket(bucketName)
                                        .key(s3Object.key())
                                        .build()
                        );

                        return FileMetadata.builder()
                                .fileId(fileId)
                                .owner(headResponse.metadata().get("owner"))
                                .originalFilename(headResponse.metadata().get("original-filename"))
                                .size(s3Object.size())
                                .contentType(headResponse.contentType())
                                .uploadedAt(headResponse.metadata().containsKey("uploaded-at")
                                        ? Instant.parse(headResponse.metadata().get("uploaded-at"))
                                        : s3Object.lastModified())
                                .s3Key(s3Object.key())
                                .build();
                    });
        } catch (Exception e) {
            log.error("Error getting file metadata for fileId: {}", fileId, e);
            return Optional.empty();
        }
    }

    public void deleteFile(String s3Key) {
        DeleteObjectRequest deleteRequest = DeleteObjectRequest.builder()
                .bucket(bucketName)
                .key(s3Key)
                .build();

        s3Client.deleteObject(deleteRequest);
    }

    public String generatePresignedUrl(String s3Key, Duration duration) {
        GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket(bucketName)
                .key(s3Key)
                .build();

        GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                .signatureDuration(duration)
                .getObjectRequest(getObjectRequest)
                .build();

        PresignedGetObjectRequest presignedRequest = s3Presigner.presignGetObject(presignRequest);
        return presignedRequest.url().toString();
    }

    private String buildS3Key(String apiKey, String fileId) {
        return "files/" + apiKey + "/" + fileId;
    }

    private String extractFileIdFromKey(String s3Key) {
        String[] parts = s3Key.split("/");
        return parts[parts.length - 1];
    }
}
