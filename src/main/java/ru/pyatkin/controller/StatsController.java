package ru.pyatkin.controller;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.pyatkin.dto.StatsDto;
import ru.pyatkin.service.FileService;

@RestController
@RequestMapping("/api/v1/stats")
@RequiredArgsConstructor
public class StatsController {

    private final FileService fileService;

    @GetMapping
    public ResponseEntity<StatsDto> getStats(HttpServletRequest request) {
        String apiKey = (String) request.getAttribute("apiKey");
        StatsDto stats = fileService.getStats(apiKey);
        return ResponseEntity.ok(stats);
    }
}
