package com.nekova.backend.web;

import com.nekova.backend.service.UserMediaService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserUploadController {

    private final UserMediaService userMediaService;

    @PostMapping("/{id}/media")
    public ResponseEntity<Map<String, String>> uploadUserMedia(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file,
            @RequestParam("type") String type
    ) {
        String url = userMediaService.uploadUserImage(id, file, type);
        return ResponseEntity.ok(Map.of("url", url));
    }
}

