package com.triparchive.trip_archive.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.triparchive.trip_archive.dto.LoginDto;

import com.triparchive.trip_archive.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import com.triparchive.trip_archive.config.SecurityConfig;

import java.util.HashMap;
import java.util.Map;

import com.triparchive.trip_archive.exception.GlobalExceptionHandler;

import org.springframework.http.HttpHeaders;

@WebMvcTest(AuthController.class)
@Import({ SecurityConfig.class, GlobalExceptionHandler.class })
public class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    public void login_Success() throws Exception {
        LoginDto user = new LoginDto();
        user.setUsername("testuser");
        user.setPassword("test1234!");

        Map<String, String> tokens = new HashMap<>();
        tokens.put("accessToken", "access-token");
        tokens.put("refreshToken", "refresh-token");

        when(userService.login(any(LoginDto.class))).thenReturn(tokens);

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(user)))
                .andExpect(status().isNoContent())
                .andExpect(header().string("Authorization", "Bearer access-token"))
                .andExpect(cookie().value("refreshToken", "refresh-token"))
                .andExpect(cookie().httpOnly("refreshToken", true))
                .andExpect(cookie().path("refreshToken", "/"));
    }

    @Test
    public void login_Failed_BadRequest() throws Exception {
        LoginDto user = new LoginDto();
        user.setUsername("unknown");
        user.setPassword("test1234!");

        when(userService.login(any(LoginDto.class))).thenThrow(new IllegalArgumentException("User not found"));

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(user)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("User not found"));
    }

    @Test
    public void login_Failed_InternalServerError() throws Exception {
        LoginDto user = new LoginDto();
        user.setUsername("testuser");
        user.setPassword("test1234!");

        when(userService.login(any(LoginDto.class))).thenThrow(new RuntimeException("Unexpected error"));

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(user)))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Internal Server Error"));
    }

    @Test
    public void logout_Success() throws Exception {
        mockMvc.perform(post("/api/auth/logout")
                .header(HttpHeaders.AUTHORIZATION, "Bearer access-token")
                .cookie(new jakarta.servlet.http.Cookie("refreshToken", "refresh-token")))
                .andExpect(status().isNoContent())
                .andExpect(cookie().maxAge("refreshToken", 0));
    }

    @Test
    public void reissue_Success() throws Exception {
        Map<String, String> tokens = new HashMap<>();
        tokens.put("accessToken", "new-access-token");
        tokens.put("refreshToken", "new-refresh-token");

        when(userService.reissue("valid-refresh-token")).thenReturn(tokens);

        mockMvc.perform(post("/api/auth/reissue")
                .cookie(new jakarta.servlet.http.Cookie("refreshToken", "valid-refresh-token")))
                .andExpect(status().isNoContent())
                .andExpect(header().string("Authorization", "Bearer new-access-token"))
                .andExpect(cookie().value("refreshToken", "new-refresh-token"))
                .andExpect(cookie().httpOnly("refreshToken", true))
                .andExpect(cookie().path("refreshToken", "/"));
    }

    @Test
    public void reissue_Failed_NoToken() throws Exception {
        mockMvc.perform(post("/api/auth/reissue"))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void reissue_Failed_InvalidToken() throws Exception {
        when(userService.reissue("invalid-refresh-token")).thenThrow(new IllegalArgumentException("Invalid Refresh Token"));

        mockMvc.perform(post("/api/auth/reissue")
                .cookie(new jakarta.servlet.http.Cookie("refreshToken", "invalid-refresh-token")))
                .andExpect(status().isUnauthorized())
                .andExpect(cookie().maxAge("refreshToken", 0));
    }
}
