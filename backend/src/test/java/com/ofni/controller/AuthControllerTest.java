package com.ofni.controller;

import com.ofni.service.JwtService;
import com.ofni.model.UserEntity;
import com.ofni.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthController")
class AuthControllerTest {

    @Mock private UserRepository userRepo;
    @Mock private PasswordEncoder encoder;
    @Mock private JwtService jwt;
    @InjectMocks
    private AuthController controller;

    private MockMvc mockMvc;

    @Test
    @DisplayName("POST /api/auth/register registra un usuario nuevo")
    void register() throws Exception {
        when(userRepo.existsByUsername("juan")).thenReturn(false);
        when(userRepo.existsByEmail("juan@test.com")).thenReturn(false);
        when(encoder.encode("password123")).thenReturn("hashed");
        when(userRepo.save(any(UserEntity.class))).thenAnswer(inv -> {
            var u = (UserEntity) inv.getArgument(0);
            u.setId(1L);
            return u;
        });
        when(jwt.generateToken(1L, "juan")).thenReturn("token-123");

        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"juan\",\"email\":\"juan@test.com\",\"password\":\"password123\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token").value("token-123"))
            .andExpect(jsonPath("$.userId").value(1))
            .andExpect(jsonPath("$.username").value("juan"));

        verify(userRepo).save(any(UserEntity.class));
    }

    @Test
    @DisplayName("POST /api/auth/register devuelve 409 si usuario ya existe")
    void registerDuplicate() throws Exception {
        when(userRepo.existsByUsername("juan")).thenReturn(true);

        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"juan\",\"email\":\"juan@test.com\",\"password\":\"password123\"}"))
            .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("POST /api/auth/login devuelve token")
    void login() throws Exception {
        var user = new UserEntity();
        user.setId(1L);
        user.setUsername("juan");
        user.setPassword("hashed");

        when(userRepo.findByUsername("juan")).thenReturn(java.util.Optional.of(user));
        when(encoder.matches("password123", "hashed")).thenReturn(true);
        when(jwt.generateToken(1L, "juan")).thenReturn("token-456");

        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"juan\",\"password\":\"password123\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token").value("token-456"));
    }
}
