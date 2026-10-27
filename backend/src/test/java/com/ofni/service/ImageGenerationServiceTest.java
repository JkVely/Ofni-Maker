package com.ofni.service;

import com.ofni.dto.ClothResponse;
import com.ofni.dto.OutfitResponse;
import com.ofni.model.Category;
import com.ofni.model.Occasion;
import com.ofni.model.Season;
import com.ofni.model.Slot;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests unitarios de ImageGenerationService (construcción de prompts).
 */
@DisplayName("ImageGenerationService")
class ImageGenerationServiceTest {

    private OutfitResponse sampleOutfit() {
        var item = new ClothResponse(
            1L, "Remera básica", "Remera de algodón",
            "/uploads/original/img.jpg", "/uploads/processed/img.jpg",
            Category.TSHIRT, Slot.TOP, "algodón",
            List.of("#FFFFFF", "#000000"),
            1, 2, false, false,
            LocalDateTime.now(), LocalDateTime.now()
        );
        return new OutfitResponse(
            1L, "Outfit casual", "Outfit para día de oficina",
            Season.SPRING, Occasion.CASUAL,
            18.0, 24.0, null, true,
            List.of(item),
            LocalDateTime.now(), LocalDateTime.now()
        );
    }

    @Test
    @DisplayName("buildOutfitPrompt genera prompt no vacío con ocasión y temperatura")
    void buildPrompt() {
        var service = new ImageGenerationService();
        var prompt = service.buildOutfitPrompt(sampleOutfit(), List.of("minimalist"));
        assertNotNull(prompt);
        assertFalse(prompt.isBlank());
        assertTrue(prompt.contains("CASUAL"));
        assertTrue(prompt.contains("18.0"));
        assertTrue(prompt.contains("Remera básica"));
    }

    @Test
    @DisplayName("Prompt incluye negative prompt")
    void promptIncludesNegative() {
        var service = new ImageGenerationService();
        var prompt = service.buildOutfitPrompt(sampleOutfit(), List.of());
        assertTrue(prompt.contains("Negative prompt:"));
        assertTrue(prompt.contains("blurry"));
    }

    @Test
    @DisplayName("isAvailable devuelve false por defecto (sin endpoint configurado)")
    void notAvailableByDefault() {
        var service = new ImageGenerationService();
        assertFalse(service.isAvailable());
    }

    @Test
    @DisplayName("getGenerationEndpoint devuelve null por defecto")
    void noEndpointByDefault() {
        var service = new ImageGenerationService();
        assertNull(service.getGenerationEndpoint());
    }
}
