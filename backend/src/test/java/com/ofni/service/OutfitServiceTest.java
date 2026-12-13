package com.ofni.service;

import com.ofni.dto.ClothResponse;
import com.ofni.dto.OutfitGenerateRequest;
import com.ofni.dto.OutfitRequest;
import com.ofni.dto.OutfitResponse;
import com.ofni.exception.InvalidOutfitException;
import com.ofni.exception.ResourceNotFoundException;
import com.ofni.model.Category;
import com.ofni.model.ClothEntity;
import com.ofni.model.OutfitEntity;
import com.ofni.model.Occasion;
import com.ofni.model.Season;
import com.ofni.model.Slot;
import com.ofni.repository.ClothRepository;
import com.ofni.repository.OutfitRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("OutfitService")
class OutfitServiceTest {

    @Mock private OutfitRepository outfitRepository;
    @Mock private ClothRepository clothRepository;
    @Mock private WeatherService weatherService;
    @Mock private OllamaClient ollama;

    @InjectMocks
    private OutfitService service;

    private ClothEntity top() {
        var c = new ClothEntity();
        c.setId(1L);
        c.setName("Remera");
        c.setCategory(Category.TSHIRT);
        c.setSlot(Slot.TOP);
        c.setUserId(42L);
        return c;
    }

    private ClothEntity bottom() {
        var c = new ClothEntity();
        c.setId(2L);
        c.setName("Jean");
        c.setCategory(Category.JEANS);
        c.setSlot(Slot.BOTTOM);
        c.setUserId(42L);
        return c;
    }

    private ClothEntity footwear() {
        var c = new ClothEntity();
        c.setId(3L);
        c.setName("Zapatillas");
        c.setCategory(Category.SNEAKERS);
        c.setSlot(Slot.FOOTWEAR);
        c.setUserId(42L);
        return c;
    }

    @Test
    @DisplayName("validateOutfit lanza InvalidOutfitException con menos de 3 items")
    void validateTooFewItems() {
        assertThrows(InvalidOutfitException.class, () -> service.validateOutfit(List.of(top())));
    }

    @Test
    @DisplayName("validateOutfit lanza si no hay TOP")
    void validateMissingTop() {
        assertThrows(InvalidOutfitException.class,
            () -> service.validateOutfit(List.of(bottom(), footwear(), bottom())));
    }

    @Test
    @DisplayName("validateOutfit lanza si no hay FOOTWEAR")
    void validateMissingFootwear() {
        assertThrows(InvalidOutfitException.class,
            () -> service.validateOutfit(List.of(top(), bottom(), bottom())));
    }

    @Test
    @DisplayName("validateOutfit acepta TOP + BOTTOM + FOOTWEAR")
    void validateValidOutfit() {
        assertDoesNotThrow(() -> service.validateOutfit(List.of(top(), bottom(), footwear())));
    }

    @Test
    @DisplayName("validateOutfit acepta DRESS + FOOTWEAR (sin BOTTOM)")
    void validateDressOutfit() {
        var dress = new ClothEntity();
        dress.setId(5L);
        dress.setName("Vestido");
        dress.setCategory(Category.DRESS);
        dress.setSlot(Slot.TOP);
        dress.setUserId(42L);
        assertDoesNotThrow(() -> service.validateOutfit(List.of(dress, footwear(), bottom())));
    }

    @Test
    @DisplayName("create lanza ResourceNotFoundException si alguna prenda no es del usuario")
    void createNotOwned() {
        var topNotOwned = top();
        topNotOwned.setUserId(99L);
        when(clothRepository.findAllById(any())).thenReturn(List.of(topNotOwned));
        var req = new OutfitRequest("Test", "desc", Season.SPRING, Occasion.CASUAL, 20.0, 25.0, List.of(1L));
        assertThrows(ResourceNotFoundException.class, () -> service.create(req, 42L));
    }

    @Test
    @DisplayName("findById lanza ResourceNotFoundException si no es del usuario")
    void findByIdNotOwned() {
        var outfit = new OutfitEntity();
        outfit.setId(1L);
        outfit.setUserId(99L);
        when(outfitRepository.findWithItemsById(1L)).thenReturn(Optional.of(outfit));
        assertThrows(ResourceNotFoundException.class, () -> service.findById(1L, 42L));
    }

    @Test
    @DisplayName("findByTemperature usa el rango del repositorio")
    void findByTemperature() {
        when(outfitRepository.findByUserIdAndTemperatureRange(42L, 22.0)).thenReturn(List.of());
        var result = service.findByTemperature(22.0, 42L);
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("warmthFloor devuelve valores correctos por temperatura")
    void warmthFloor() {
        when(weatherService.getCurrentTemperature(123.0, 456.0))
            .thenReturn(new WeatherService.WeatherResult(22.0, "°C"));
        when(clothRepository.findByUserIdAndWarmthScoreGreaterThanEqual(42L, 2))
            .thenReturn(List.of(top(), bottom(), footwear()));
        when(ollama.generateOutfit(any(), eq(Occasion.CASUAL), eq(22.0)))
            .thenReturn("{\"selected_ids\":[1,2,3],\"name\":\"Test\"}");
        when(clothRepository.findAllById(List.of(1L, 2L, 3L)))
            .thenReturn(List.of(top(), bottom(), footwear()));
        when(outfitRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var req = new OutfitGenerateRequest(Occasion.CASUAL, 123.0, 456.0);
        var result = service.generate(req, 42L);
        assertNotNull(result);
        assertEquals("Test", result.name());
        verify(clothRepository).findByUserIdAndWarmthScoreGreaterThanEqual(42L, 2);
    }
}
