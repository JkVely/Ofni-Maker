package com.ofni.service;

import com.ofni.dto.OutfitResponse;
import org.springframework.stereotype.Service;
import java.util.List;

/**
 * Generación de imágenes de outfit (FR-20).
 *
 * Este servicio prepara el pipeline para generar una imagen visual del outfit
 * recomendado. Por ahora expone el prompt optimizado para Stable Diffusion /
 * ComfyUI y un endpoint de placeholder. Para activar generación real, conectar
 * con un servicio ComfyUI o API de generación de imágenes (ver documentación en
 * la Wiki).
 */
@Service
public class ImageGenerationService {

    private static final String DEFAULT_NEGATIVE_PROMPT =
        "blurry, low resolution, distorted, extra limbs, bad anatomy, "
        + "watermark, text, logo, cropped, cut off, poor lighting";

    /**
     * Construye un prompt optimizado para generación de imagen de outfit
     * basado en las prendas seleccionadas.
     */
    public String buildOutfitPrompt(OutfitResponse outfit, List<String> styleReferences) {
        var itemsDesc = outfit.items().stream()
            .map(item -> "- %s de %s, color %s, %s"
                .formatted(item.name(), item.category(), 
                    item.colorPalette() != null && !item.colorPalette().isEmpty() 
                        ? item.colorPalette().get(0) : "neutro",
                    item.material() != null ? item.material() : "tela"))
            .reduce((a, b) -> a + "\n" + b)
            .orElse("");

        return """
            A professional fashion photograph of a complete outfit worn by a model,
            studio lighting, neutral background, high detail, 8k, realistic textures.
            
            OCCASION: %s
            TEMPERATURE: %.1f°C to %.1f°C
            
            OUTFIT ITEMS:
            %s
            
            STYLE: %s, harmonious color palette, coherent layers, season-appropriate.
            
            Negative prompt: %s
            """.formatted(
            outfit.occasion(),
            outfit.minTemperature() != null ? outfit.minTemperature() : 20.0,
            outfit.maxTemperature() != null ? outfit.maxTemperature() : 25.0,
            itemsDesc,
            styleReferences != null && !styleReferences.isEmpty() 
                ? String.join(", ", styleReferences) 
                : "casual, clean, minimalist",
            DEFAULT_NEGATIVE_PROMPT
        );
    }

    /**
     * Devuelve la URL de generación si está configurada un servicio externo
     * (ComfyUI, Stable Diffusion API, etc.). Retorna null si no hay proveedor.
     */
    public String getGenerationEndpoint() {
        // En futuro: leer de app.image-generation.endpoint
        return null;
    }

    /**
     * Indica si la generación de imágenes está disponible.
     */
    public boolean isAvailable() {
        return getGenerationEndpoint() != null;
    }
}
