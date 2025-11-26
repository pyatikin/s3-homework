package ru.pyatkin.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileMetadata {
    private String fileId;
    private String owner;
    private String originalFilename;
    private Long size;
    private String contentType;
    private Instant uploadedAt;
    private String s3Key;
}
