package com.ofni.controller;

import com.ofni.dto.ClothResponse;
import com.ofni.model.Category;
import com.ofni.model.ClothEntity;
import com.ofni.model.Slot;
import com.ofni.security.UserPrincipal;
import com.ofni.service.ClothService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ClothController")
class ClothControllerTest {

    @Mock private ClothService service;
    @InjectMocks
    private ClothController controller;

    private MockMvc mockMvc;

    private void setupAuth(Long userId) {
        var principal = new UserPrincipal(userId, "testuser");
        SecurityContextHolder.getContext()
            .setAuthentication(org.springframework.security.authentication
                .UsernamePasswordAuthenticationToken.authenticated(principal, null, List.of()));
    }

    @Test
    @DisplayName("GET /api/cloths devuelve lista de prendas del usuario")
    void listClothes() throws Exception {
        setupAuth(42L);

        var item = new ClothEntity();
        item.setId(1L);
        item.setName("Remera");
        item.setCategory(Category.TSHIRT);
        item.setSlot(Slot.TOP);
        item.setUserId(42L);
        item.setCreatedAt(LocalDateTime.now());
        item.setUpdatedAt(LocalDateTime.now());

        var response = new ClothResponse(
            1L, "Remera", "Una remera",
            "/uploads/original/img.jpg", "/uploads/processed/img.jpg",
            Category.TSHIRT, Slot.TOP, "algodón",
            List.of("#FFFFFF"), 1, 2, false, false,
            LocalDateTime.now(), LocalDateTime.now(),
            "/uploads/original/img.jpg", "/uploads/processed/img.jpg"
        );

        var page = new PageImpl<>(List.of(response), PageRequest.of(0, 20), 1);
        when(service.findAllByUser(eq(42L), any(Pageable.class))).thenReturn(page);

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
            .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
            .build();

        mockMvc.perform(get("/api/cloths"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].name").value("Remera"))
            .andExpect(jsonPath("$.content[0].category").value("TSHIRT"));

        verify(service).findAllByUser(eq(42L), any(Pageable.class));
    }

    @Test
    @DisplayName("POST /api/cloths sube una prenda")
    void uploadCloth() throws Exception {
        setupAuth(42L);

        var jpegBytes = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0};
        var file = new MockMultipartFile("image", "foto.jpg", MediaType.IMAGE_JPEG_VALUE, jpegBytes);
        var response = new ClothResponse(
            1L, "Remera", "Una remera",
            "/uploads/original/img.jpg", "/uploads/processed/img.jpg",
            Category.TSHIRT, Slot.TOP, "algodón",
            List.of("#FFFFFF"), 1, 2, false, false,
            LocalDateTime.now(), LocalDateTime.now(),
            "/uploads/original/img.jpg", "/uploads/processed/img.jpg"
        );

        when(service.save(eq("foto.jpg"), any(byte[].class), eq(42L))).thenReturn(response);

        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(multipart("/api/cloths").file(file))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Remera"));

        verify(service).save("foto.jpg", jpegBytes, 42L);
    }
}
