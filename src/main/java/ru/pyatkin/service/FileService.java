package ru.pyatkin.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import ru.pyatkin.dto.*;
import ru.pyatkin.exception.FileNotFoundException;
import ru.pyatkin.exception.ForbiddenException;
import ru.pyatkin.model.FileMetadata;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FileService {

    private final S3Service s3Service;

    public UploadResponseDto uploadFile(String apiKey, MultipartFile file) throws IOException {
        FileMetadata metadata = s3Service.uploadFile(apiKey, file);
        return UploadResponseDto.builder()
                .fileId(metadata.getFileId())
                .filename(metadata.getOriginalFilename())
                .size(metadata.getSize())
                .message("File uploaded successfully")
                .build();
    }

    public FileListDto listFiles(String apiKey) {
        List<FileMetadata> files = s3Service.listUserFiles(apiKey);
        List<FileInfoDto> fileDtos = files.stream()
                .map(this::toFileInfoDto)
                .collect(Collectors.toList());
        return FileListDto.builder().files(fileDtos).build();
    }

    public FileInfoDto getFileInfo(String apiKey, String fileId) {
        FileMetadata metadata = s3Service.getFileMetadata(fileId)
                .orElseThrow(() -> new FileNotFoundException("File not found"));

        if (!metadata.getOwner().equals(apiKey)) {
            throw new ForbiddenException("Access denied");
        }

        return toFileInfoDto(metadata);
    }

    public ShareResponseDto createShareLink(String apiKey, String fileId, Integer expiresIn) {
        FileMetadata metadata = s3Service.getFileMetadata(fileId)
                .orElseThrow(() -> new FileNotFoundException("File not found"));

        if (!metadata.getOwner().equals(apiKey)) {
            throw new ForbiddenException("Access denied");
        }

        Duration duration = Duration.ofSeconds(expiresIn);
        String presignedUrl = s3Service.generatePresignedUrl(metadata.getS3Key(), duration);
        Instant expiresAt = Instant.now().plus(duration);

        return ShareResponseDto.builder()
                .url(presignedUrl)
                .expiresAt(expiresAt)
                .build();
    }

    public void deleteFile(String apiKey, String fileId) {
        FileMetadata metadata = s3Service.getFileMetadata(fileId)
                .orElseThrow(() -> new FileNotFoundException("File not found"));

        if (!metadata.getOwner().equals(apiKey)) {
            throw new ForbiddenException("Access denied");
        }

        s3Service.deleteFile(metadata.getS3Key());
    }

    public StatsDto getStats(String apiKey) {
        List<FileMetadata> files = s3Service.listUserFiles(apiKey);
        long totalFiles = files.size();
        long totalSize = files.stream().mapToLong(FileMetadata::getSize).sum();

        return StatsDto.builder()
                .totalFiles(totalFiles)
                .totalSize(totalSize)
                .build();
    }

    private FileInfoDto toFileInfoDto(FileMetadata metadata) {
        return FileInfoDto.builder()
                .fileId(metadata.getFileId())
                .filename(metadata.getOriginalFilename())
                .size(metadata.getSize())
                .contentType(metadata.getContentType())
                .uploadedAt(metadata.getUploadedAt())
                .build();
    }
}
