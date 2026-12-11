package com.ofni.controller;

import com.ofni.security.UserPrincipal;
import com.ofni.service.PersonalPhotoService;
import com.ofni.util.ImageUploadValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Sube la foto personal del usuario (selfie) para usar en el Virtual Try-On
 * ("¿cómo luciría en mi?"). La imagen se guarda en uploads/personal/ y se devuelve
 * la URL pública accesible vía HTTP.
 */
@RestController
@RequestMapping("/api/users")
public class PersonalPhotoController {

    private static final Logger log = LoggerFactory.getLogger(PersonalPhotoController.class);

    private final PersonalPhotoService photoService;

    public PersonalPhotoController(PersonalPhotoService photoService) {
        this.photoService = photoService;
    }

    @PostMapping(value = "/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> uploadPhoto(
        @RequestParam("image") MultipartFile image
    ) {
        ImageUploadValidator.validate(image);
        var user = currentUser();
        String imageUrl;
        try {
            imageUrl = photoService.savePersonalPhoto(
                image.getOriginalFilename(),
                image.getBytes(),
                user.userId()
            );
        } catch (IOException e) {
            log.error("No se pudo leer la imagen personal subida (userId={})", user.userId(), e);
            throw new ResponseStatusException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "No se pudo procesar la imagen subida. Intenta de nuevo."
            );
        }

        var result = new LinkedHashMap<String, Object>();
        result.put("imageUrl", imageUrl);
        result.put("userId", user.userId());
        return ResponseEntity.ok(result);
    }

    private UserPrincipal currentUser() {
        return (UserPrincipal) SecurityContextHolder.getContext()
            .getAuthentication().getPrincipal();
    }
}
