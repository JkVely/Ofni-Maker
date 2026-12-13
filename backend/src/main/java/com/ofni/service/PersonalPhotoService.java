package com.ofni.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.UUID;

/**
 * Guarda fotos personales (selfie/foto de usuario) para usar en el Virtual Try-On.
 * Las imágenes se almacenan en uploads/personal/ y se devuelve la URL pública
 * accesible vía /uploads/personal/{archivo}.
 */
@Service
public class PersonalPhotoService {

    @Value("${app.uploads.directory:./uploads}")
    private String uploadDirStr;

    private Path uploadDir;

    public String savePersonalPhoto(String originalFilename, byte[] imageBytes, Long userId) {
        try {
            var personalDir = Path.of(uploadDirStr, "personal");
            Files.createDirectories(personalDir);

            var safeFilename = sanitizeFilename(originalFilename);
            var uniqueName = userId + "_" + Instant.now().toEpochMilli() + "_" + safeFilename;
            var targetPath = personalDir.resolve(uniqueName);
            Files.write(targetPath, imageBytes);

            return "/uploads/personal/" + uniqueName;
        } catch (Exception e) {
            throw new RuntimeException("Failed to save personal photo", e);
        }
    }

    public Path getPersonalPhoto(Long userId) {
        var personalDir = Path.of(uploadDirStr, "personal");
        var prefix = userId.toString();
        try (var stream = Files.list(personalDir)) {
            return stream
                .filter(p -> {
                    var fileName = p.getFileName().toString();
                    int sep = fileName.indexOf('_');
                    return sep > 0 && fileName.substring(0, sep).equals(prefix);
                })
                .findFirst()
                .orElse(null);
        } catch (Exception e) {
            return null;
        }
    }

    private static String sanitizeFilename(String name) {
        if (name == null) return "photo";
        return name.replaceAll("[\\.\\./\\\\]", "_")
            .replaceAll("[^a-zA-Z0-9._-]", "_")
            .replaceAll("_{2,}", "_")
            .replaceAll("^_|_$", "");
    }
}
