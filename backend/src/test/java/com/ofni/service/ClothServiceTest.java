package com.ofni.service;

import com.ofni.dto.ClothResponse;
import com.ofni.exception.ResourceNotFoundException;
import com.ofni.model.Category;
import com.ofni.model.ClothEntity;
import com.ofni.model.Slot;
import com.ofni.repository.ClothRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ClothService")
class ClothServiceTest {

    @Mock private ClothRepository repository;
    @Mock private FashionpediaService fashionpedia;
    @Mock private ColorExtractionService colors;
    @Mock private OllamaClient ollama;
    @Mock private BackgroundRemovalService backgroundRemoval;

    @InjectMocks
    private ClothService service;

    private ClothEntity sampleEntity() {
        var e = new ClothEntity();
        e.setId(1L);
        e.setName("Remera");
        e.setCategory(Category.TSHIRT);
        e.setSlot(Slot.TOP);
        e.setUserId(42L);
        e.setCreatedAt(LocalDateTime.now());
        e.setUpdatedAt(LocalDateTime.now());
        return e;
    }

    @Test
    @DisplayName("findAllByUser devuelve lista vacía cuando no hay prendas")
    void findAllByUserEmpty() {
        var pageable = PageRequest.of(0, 20);
        when(repository.findByUserId(42L, pageable)).thenReturn(Page.empty());
        var result = service.findAllByUser(42L, pageable);
        assertTrue(result.getContent().isEmpty());
    }

    @Test
    @DisplayName("findById devuelve la prenda si pertenece al usuario")
    void findByIdOwned() {
        var entity = sampleEntity();
        when(repository.findById(1L)).thenReturn(Optional.of(entity));
        var result = service.findById(1L, 42L);
        assertNotNull(result);
        assertEquals(1L, result.id());
    }

    @Test
    @DisplayName("findById lanza ResourceNotFoundException si no pertenece al usuario")
    void findByIdNotOwned() {
        var entity = sampleEntity();
        entity.setUserId(99L);
        when(repository.findById(1L)).thenReturn(Optional.of(entity));
        assertThrows(ResourceNotFoundException.class, () -> service.findById(1L, 42L));
    }

    @Test
    @DisplayName("delete elimina solo si pertenece al usuario")
    void deleteOwned() {
        var entity = sampleEntity();
        when(repository.findById(1L)).thenReturn(Optional.of(entity));
        service.delete(1L, 42L);
        verify(repository).delete(entity);
    }

    @Test
    @DisplayName("delete lanza ResourceNotFoundException si no pertenece al usuario")
    void deleteNotOwned() {
        var entity = sampleEntity();
        entity.setUserId(99L);
        when(repository.findById(1L)).thenReturn(Optional.of(entity));
        assertThrows(ResourceNotFoundException.class, () -> service.delete(1L, 42L));
        verify(repository, never()).delete(any());
    }

    @Test
    @DisplayName("findBySlot filtra por slot y usuario")
    void findBySlot() {
        var entity = sampleEntity();
        when(repository.findByUserIdAndSlot(42L, Slot.TOP)).thenReturn(List.of(entity));
        var result = service.findBySlot("TOP", 42L);
        assertEquals(1, result.size());
        assertEquals(Slot.TOP, result.get(0).slot());
    }
}
