package ru.pyatkin.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileInfoDto {
    private String fileId;
    private String filename;
    private Long size;
    private String contentType;
    private Instant uploadedAt;
}
