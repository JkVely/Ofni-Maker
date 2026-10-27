package com.ofni.dto;

import com.ofni.model.Occasion;
import com.ofni.model.Season;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Respuesta de un outfit. Incluye ruta local (para compatibilidad)
 * y URL pública lista para usar en el frontend.
 */
public record OutfitResponse(
    Long id,
    String name,
    String description,
    Season season,
    Occasion occasion,
    Double minTemperature,
    Double maxTemperature,
    String imagePath,
    Boolean generatedByAi,
    List<ClothResponse> items,
    LocalDateTime createdAt,
    LocalDateTime updatedAt,
    String imageUrl
) {}
