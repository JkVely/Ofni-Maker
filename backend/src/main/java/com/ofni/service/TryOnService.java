package com.ofni.service;

import com.ofni.dto.OutfitResponse;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import static org.springframework.http.HttpStatus.*;

/**
 * Servicio de Virtual Try-On: "¿cómo luciría en mi?".
 *
 * Orquesta la generación de una imagen de la persona usando el outfit recomendado,
 * delegando en ImageGenerationService que llama a ComfyUI localmente.
 */
@Service
public class TryOnService {

    private final ImageGenerationService imageGeneration;

    public TryOnService(ImageGenerationService imageGeneration) {
        this.imageGeneration = imageGeneration;
    }

    /**
     * Genera una imagen de la persona usando el outfit recomendado.
     * inputImagePath: ruta de la foto de la persona (debe existir en uploads).
     */
    public String generateTryOn(String inputImagePath, OutfitResponse outfit) {
        if (!imageGeneration.isAvailable()) {
            throw new ResponseStatusException(SERVICE_UNAVAILABLE,
                "Servicio de generación de imagen no disponible. Verifica que ComfyUI esté corriendo.");
        }

        return imageGeneration.tryOnOutfit(inputImagePath, outfit);
    }

    public boolean isAvailable() {
        return imageGeneration.isAvailable();
    }
}
