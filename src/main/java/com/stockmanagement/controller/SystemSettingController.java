package com.stockmanagement.controller;

import com.stockmanagement.service.FileStorageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.Map;

@RestController
@RequestMapping("/api/settings")
public class SystemSettingController {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private FileStorageService fileStorageService;

    @GetMapping("/logo")
    public ResponseEntity<?> getLogo() {
        try {
            String logoPath = jdbcTemplate.queryForObject(
                    "SELECT key_value FROM settings WHERE key_name = 'logo_path'",
                    String.class
            );
            return ResponseEntity.ok(Map.of("logoPath", logoPath != null ? logoPath : ""));
        } catch (org.springframework.dao.EmptyResultDataAccessException e) {
            return ResponseEntity.ok(Map.of("logoPath", ""));
        }
    }

    @PostMapping("/logo")
    public ResponseEntity<?> uploadLogo(@RequestParam("logo") MultipartFile file) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "File is empty."));
        }

        // Validate file size (max 2MB)
        if (file.getSize() > 2 * 1024 * 1024) {
            return ResponseEntity.badRequest().body(Map.of("message", "Logo file size must be less than 2MB."));
        }

        // Validate content type & extension
        String contentType = file.getContentType();
        String originalName = file.getOriginalFilename();
        boolean isValidType = false;

        if (contentType != null && (
                contentType.equals("image/png") ||
                contentType.equals("image/jpeg") ||
                contentType.equals("image/jpg") ||
                contentType.equals("image/svg+xml")
        )) {
            isValidType = true;
        }

        if (originalName != null) {
            String lower = originalName.toLowerCase();
            if (lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".svg")) {
                isValidType = true;
            }
        }

        if (!isValidType) {
            return ResponseEntity.badRequest().body(Map.of("message", "Only SVG, PNG, and JPG/JPEG files are supported."));
        }

        try {
            String pathSnippet = fileStorageService.storeFile(file);
            String logoPath = "/api" + pathSnippet; // Prefix /api so it maps /api/uploads/filename

            // Save in database settings table
            jdbcTemplate.update(
                    "INSERT INTO settings (key_name, key_value) VALUES ('logo_path', ?) ON DUPLICATE KEY UPDATE key_value = ?",
                    logoPath, logoPath
            );

            return ResponseEntity.ok(Map.of("logoPath", logoPath));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("message", "Failed to store logo file: " + e.getMessage()));
        }
    }

    @DeleteMapping("/logo")
    public ResponseEntity<?> deleteLogo() {
        jdbcTemplate.update(
                "INSERT INTO settings (key_name, key_value) VALUES ('logo_path', '') ON DUPLICATE KEY UPDATE key_value = ''"
        );
        return ResponseEntity.ok(Map.of("logoPath", ""));
    }
}
