package com.ofni.service;

import com.ofni.config.UploadProperties;
import com.ofni.dto.OutfitResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.springframework.http.HttpStatus.*;

/**
 * Servicio de Virtual Try-On: "¿cómo luciría en mi?".
 *
 * Orquesta la generación de una imagen de la persona usando el outfit recomendado,
 * delegando en ImageGenerationService que llama a ComfyUI localmente.
 *
 * Recibe URLs públicas (ej. /uploads/personal/selfie.jpg) y las convierte a rutas
 * locales del servidor para pasarlas al pipeline de generación de imagen.
 */
@Service
public class TryOnService {

    private final ImageGenerationService imageGeneration;

    @Value("${app.uploads.directory:./uploads}")
    private String uploadDirStr = "./uploads";

    public TryOnService(ImageGenerationService imageGeneration) {
        this.imageGeneration = imageGeneration;
    }

    /**
     * Genera una imagen de la persona usando el outfit recomendado.
     * inputImageUrl: URL pública de la foto de la persona (ej. /uploads/personal/selfie.jpg).
     */
    public String generateTryOn(String inputImageUrl, OutfitResponse outfit) {
        if (!imageGeneration.isAvailable()) {
            throw new ResponseStatusException(SERVICE_UNAVAILABLE,
                "Servicio de generación de imagen no disponible. Verifica que ComfyUI esté corriendo.");
        }

        var localPath = toLocalPath(inputImageUrl);
        if (localPath == null || !Files.exists(localPath)) {
            throw new ResponseStatusException(BAD_REQUEST,
                "La foto personal no existe en el servidor: " + inputImageUrl);
        }

        return imageGeneration.tryOnOutfit(localPath.toString().replace("\\", "/"), outfit);
    }

    public boolean isAvailable() {
        return imageGeneration.isAvailable();
    }

    /**
     * Convierte una URL pública (/uploads/personal/selfie.jpg) en una ruta local
     * del sistema de archivos (./uploads/personal/selfie.jpg).
     */
    private Path toLocalPath(String publicUrl) {
        if (publicUrl == null || publicUrl.isBlank()) return null;
        var relative = publicUrl.startsWith("/uploads/")
            ? publicUrl.substring("/uploads/".length())
            : (publicUrl.startsWith("/") ? publicUrl.substring(1) : publicUrl);
        return Path.of(uploadDirStr, relative);
    }
}
