package com.ofni.service;

import com.ofni.dto.OutfitResponse;
import com.ofni.model.AiModelInfo;
import com.ofni.service.ai.ComfyUiClient;
import com.ofni.service.ai.Guardrails;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("TryOnService")
class TryOnServiceTest {

    @Mock private ImageGenerationService imageGeneration;
    @InjectMocks
    private TryOnService service;

    @Test
    @DisplayName("generateTryOn delega en ImageGenerationService")
    void delegatesToImageGeneration() {
        var outfit = new OutfitResponse(
            1L, "Outfit test", null, null, null, 20.0, 25.0, null, true,
            java.util.List.of(), null, null
        );

        when(imageGeneration.isAvailable()).thenReturn(true);
        when(imageGeneration.tryOnOutfit("/uploads/persona.jpg", outfit))
            .thenReturn("/uploads/generated/tryon_1.png");

        var result = service.generateTryOn("/uploads/persona.jpg", outfit);

        assertEquals("/uploads/generated/tryon_1.png", result);
        verify(imageGeneration).tryOnOutfit("/uploads/persona.jpg", outfit);
    }

    @Test
    @DisplayName("isAvailable delega en ImageGenerationService")
    void delegatesAvailability() {
        when(imageGeneration.isAvailable()).thenReturn(false);
        assertFalse(service.isAvailable());

        when(imageGeneration.isAvailable()).thenReturn(true);
        assertTrue(service.isAvailable());
    }

    @Test
    @DisplayName("generateTryOn lanza error cuando ImageGeneration no está disponible")
    void notAvailable() {
        when(imageGeneration.isAvailable()).thenReturn(false);

        var outfit = new OutfitResponse(
            1L, "Test", null, null, null, 20.0, 25.0, null, true,
            java.util.List.of(), null, null
        );

        assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> service.generateTryOn("/uploads/persona.jpg", outfit));
    }
}
