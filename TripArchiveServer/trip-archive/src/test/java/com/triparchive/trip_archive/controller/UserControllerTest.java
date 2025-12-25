package com.triparchive.trip_archive.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.triparchive.trip_archive.config.SecurityConfig;
import com.triparchive.trip_archive.dto.NicknameUpdateDto;
import com.triparchive.trip_archive.exception.GlobalExceptionHandler;
import com.triparchive.trip_archive.service.FirebaseStorageService;
import com.triparchive.trip_archive.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.HashMap;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.triparchive.trip_archive.entity.User;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

@WebMvcTest(UserController.class)
@Import({ SecurityConfig.class, GlobalExceptionHandler.class })
public class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private FirebaseStorageService firebaseStorageService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    public void getProfileImage_Success() throws Exception {
        // given
        String token = "valid-access-token";
        String imageUrl = "https://firebase-storage/image.jpg";
        User user = new User();
        user.setUrl(imageUrl);

        when(userService.getUserInfo(token)).thenReturn(user);

        // when & then
        mockMvc.perform(get("/api/users/profile")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().string(imageUrl));
    }

    @Test
    public void deleteProfileImage_Success() throws Exception {
        // given
        String token = "valid-access-token";
        String imageUrl = "https://firebase-storage/image.jpg";
        User user = new User();
        user.setUrl(imageUrl);

        Map<String, String> tokens = new HashMap<>();
        tokens.put("accessToken", "new-access-token");
        tokens.put("refreshToken", "new-refresh-token");

        when(userService.getUserInfo(token)).thenReturn(user);
        when(userService.updateProfileImage(eq(token), eq(null))).thenReturn(tokens);

        // when & then
        mockMvc.perform(delete("/api/users/profile")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.AUTHORIZATION, "Bearer new-access-token"))
                .andExpect(content().string("프로필 사진이 삭제되었습니다."));
    }

    @Test
    public void uploadProfileImage_Success() throws Exception {
        // given
        String token = "valid-access-token";
        String imageUrl = "https://firebase-storage/image.jpg";
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "image.jpg",
                MediaType.IMAGE_JPEG_VALUE,
                "test image content".getBytes()
        );

        Map<String, String> tokens = new HashMap<>();
        tokens.put("accessToken", "new-access-token");
        tokens.put("refreshToken", "new-refresh-token");

        when(firebaseStorageService.uploadFile(any())).thenReturn(imageUrl);
        when(userService.updateProfileImage(eq(token), eq(imageUrl))).thenReturn(tokens);

        // when & then
        mockMvc.perform(multipart("/api/users/profile")
                .file(file)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().string(imageUrl))
                .andExpect(header().string(HttpHeaders.AUTHORIZATION, "Bearer new-access-token"));
    }

    @Test
    public void updateNickname_Success() throws Exception {
        // given
        String token = "valid-access-token";
        NicknameUpdateDto updateDto = new NicknameUpdateDto();
        updateDto.setNickname("newNickname");

        Map<String, String> tokens = new HashMap<>();
        tokens.put("accessToken", "new-access-token");
        tokens.put("refreshToken", "new-refresh-token");

        when(userService.updateNickname(eq(token), eq("newNickname"))).thenReturn(tokens);

        // when & then
        mockMvc.perform(patch("/api/users/nickname")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateDto)))
                .andExpect(status().isNoContent())
                .andExpect(header().string(HttpHeaders.AUTHORIZATION, "Bearer new-access-token"));
    }



    @Test
    public void updateNickname_Failed_InvalidToken() throws Exception {
        String token = "invalid-token";
        NicknameUpdateDto updateDto = new NicknameUpdateDto();
        updateDto.setNickname("newNickname");

        when(userService.updateNickname(eq(token), any())).thenThrow(new IllegalArgumentException("Invalid Token"));

        mockMvc.perform(patch("/api/users/nickname")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateDto)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    public void updateNickname_Failed_InvalidInput() throws Exception {
        String token = "valid-token";
        NicknameUpdateDto updateDto = new NicknameUpdateDto();
        updateDto.setNickname(""); // Invalid: Empty nickname

        mockMvc.perform(patch("/api/users/nickname")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status_code").value(400))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    public void updateNickname_Failed_DuplicateNickname() throws Exception {
        String token = "valid-token";
        NicknameUpdateDto updateDto = new NicknameUpdateDto();
        updateDto.setNickname("duplicateNickname");

        when(userService.updateNickname(eq(token), eq("duplicateNickname")))
                .thenThrow(new IllegalArgumentException("Nickname already exists"));

        mockMvc.perform(patch("/api/users/nickname")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status_code").value(400))
                .andExpect(jsonPath("$.message").value("Nickname already exists"));
    }
}
