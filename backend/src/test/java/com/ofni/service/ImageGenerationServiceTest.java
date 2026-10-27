package com.ofni.service;

import com.ofni.config.UploadProperties;
import com.ofni.dto.ClothResponse;
import com.ofni.dto.OutfitResponse;
import com.ofni.model.Category;
import com.ofni.model.Occasion;
import com.ofni.model.Season;
import com.ofni.model.Slot;
import com.ofni.service.ai.ComfyUiClient;
import com.ofni.service.ai.Guardrails;
import com.ofni.service.ai.GuardrailsResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("ImageGenerationService")
class ImageGenerationServiceTest {

    @Mock private ComfyUiClient comfyUi;
    @Mock private UploadProperties uploadProperties;
    @Mock private Guardrails guardrails;

    @InjectMocks
    private ImageGenerationService service;

    private void setEnabled(boolean enabled) {
        ReflectionTestUtils.setField(service, "enabled", enabled);
    }

    private OutfitResponse sampleOutfit() {
        var item = new ClothResponse(
            1L, "Remera básica", "Remera de algodón",
            "/uploads/original/img.jpg", "/uploads/processed/img.jpg",
            Category.TSHIRT, Slot.TOP, "algodón",
            List.of("#FFFFFF", "#000000"),
            1, 2, false, false,
            LocalDateTime.now(), LocalDateTime.now(),
            "/uploads/original/img.jpg", "/uploads/processed/img.jpg"
        );
        return new OutfitResponse(
            1L, "Outfit casual", "Outfit para día de oficina",
            Season.SPRING, Occasion.CASUAL,
            18.0, 24.0, null, true,
            List.of(item),
            LocalDateTime.now(), LocalDateTime.now(),
            null
        );
    }

    @Test
    @DisplayName("isAvailable devuelve false cuando ComfyUI no es alcanzable")
    void notAvailableWhenComfyUiDown() {
        setEnabled(true);
        when(comfyUi.isReachable()).thenReturn(false);
        when(uploadProperties.getDirectory()).thenReturn("./uploads");

        assertFalse(service.isAvailable());
    }

    @Test
    @DisplayName("isAvailable devuelve true cuando ComfyUI está arriba y enabled=true")
    void availableWhenComfyUiUp() {
        setEnabled(true);
        when(comfyUi.isReachable()).thenReturn(true);
        when(uploadProperties.getDirectory()).thenReturn("./uploads");

        assertTrue(service.isAvailable());
    }

    @Test
    @DisplayName("isAvailable devuelve false cuando enabled=false")
    void notAvailableWhenDisabled() {
        setEnabled(false);
        when(comfyUi.isReachable()).thenReturn(true);

        assertFalse(service.isAvailable());
    }

    @Test
    @DisplayName("generateOutfitImage lanza error cuando prompt es bloqueado por guardrails")
    void blockedPrompt() {
        setEnabled(true);
        when(guardrails.validateImagePrompt(anyString()))
            .thenReturn(new GuardrailsResult(false, "término no permitido"));

        var outfit = sampleOutfit();
        assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> service.generateOutfitImage(outfit, "casual"));
    }

    @Test
    @DisplayName("getImageModelInfo devuelve info del modelo Qwen-Image-2.1")
    void modelInfo() {
        setEnabled(true);
        when(comfyUi.isReachable()).thenReturn(true);
        when(uploadProperties.getDirectory()).thenReturn("./uploads");

        var info = service.getImageModelInfo();
        assertNotNull(info);
        assertEquals("qwen-image-2-1-quantized", info.id());
        assertEquals(com.ofni.model.ModelType.IMAGE_GENERATION, info.type());
        assertTrue(info.installed());
    }
}
