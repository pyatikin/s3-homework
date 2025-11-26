package ru.pyatkin.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import ru.pyatkin.dto.*;
import ru.pyatkin.service.FileService;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/files")
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;

    @PostMapping("/upload")
    public ResponseEntity<UploadResponseDto> uploadFile(
            @RequestParam("file") MultipartFile file,
            HttpServletRequest request) throws IOException {

        String apiKey = (String) request.getAttribute("apiKey");
        UploadResponseDto response = fileService.uploadFile(apiKey, file);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<FileListDto> listFiles(HttpServletRequest request) {
        String apiKey = (String) request.getAttribute("apiKey");
        FileListDto response = fileService.listFiles(apiKey);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{file_id}")
    public ResponseEntity<FileInfoDto> getFileInfo(
            @PathVariable("file_id") String fileId,
            HttpServletRequest request) {

        String apiKey = (String) request.getAttribute("apiKey");
        FileInfoDto response = fileService.getFileInfo(apiKey, fileId);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{file_id}/share")
    public ResponseEntity<ShareResponseDto> createShareLink(
            @PathVariable("file_id") String fileId,
            @Valid @RequestBody ShareRequestDto shareRequest,
            HttpServletRequest request) {

        String apiKey = (String) request.getAttribute("apiKey");
        ShareResponseDto response = fileService.createShareLink(apiKey, fileId, shareRequest.getExpiresIn());
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{file_id}")
    public ResponseEntity<Map<String, String>> deleteFile(
            @PathVariable("file_id") String fileId,
            HttpServletRequest request) {

        String apiKey = (String) request.getAttribute("apiKey");
        fileService.deleteFile(apiKey, fileId);

        Map<String, String> response = new HashMap<>();
        response.put("message", "File deleted successfully");
        return ResponseEntity.ok(response);
    }
}
