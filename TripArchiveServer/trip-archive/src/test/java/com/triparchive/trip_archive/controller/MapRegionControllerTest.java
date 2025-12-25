package com.triparchive.trip_archive.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.triparchive.trip_archive.config.SecurityConfig;
import com.triparchive.trip_archive.dto.MapRegionDto;
import com.triparchive.trip_archive.exception.GlobalExceptionHandler;
import com.triparchive.trip_archive.service.MapRegionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Arrays;
import java.util.List;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MapRegionController.class)
@Import({ SecurityConfig.class, GlobalExceptionHandler.class })
public class MapRegionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MapRegionService mapRegionService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    public void getMapRegions_Success() throws Exception {
        // given
        String token = "valid-token";
        MapRegionDto region1 = new MapRegionDto();
        region1.setProvince("Gangwon-do");
        region1.setCity("Goseong-gun");
        region1.setColor("#FF6B6B");
        region1.setColorName("Coral");

        MapRegionDto region2 = new MapRegionDto();
        region2.setProvince("Gangwon-do");
        region2.setCity("Sokcho-si");
        region2.setColor("#54A0FF");
        region2.setColorName("Blue");

        List<MapRegionDto> regions = Arrays.asList(region1, region2);

        when(mapRegionService.getMapRegions(eq(token))).thenReturn(regions);

        // when & then
        mockMvc.perform(get("/api/map/regions")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("지도 색칠 데이터 조회에 성공하였습니다."))
                .andExpect(jsonPath("$.data.regions[0].province").value("Gangwon-do"))
                .andExpect(jsonPath("$.data.regions[0].city").value("Goseong-gun"))
                .andExpect(jsonPath("$.data.regions[0].color").value("#FF6B6B"))
                .andExpect(jsonPath("$.data.regions[0].colorName").value("Coral"))
                .andExpect(jsonPath("$.data.regions[1].city").value("Sokcho-si"));
    }

    @Test
    public void getMapRegions_Unauthorized_InvalidToken() throws Exception {
        String token = "invalid-token";
        when(mapRegionService.getMapRegions(eq(token))).thenThrow(new IllegalArgumentException("Invalid Token"));

        mockMvc.perform(get("/api/map/regions")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());
    }

    @Test
    public void getMapRegions_Unauthorized_UserNotFound() throws Exception {
        String token = "valid-token-deleted-user";
        when(mapRegionService.getMapRegions(eq(token))).thenThrow(new IllegalArgumentException("User not found"));

        mockMvc.perform(get("/api/map/regions")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());
    }

    @Test
    public void getMapRegions_Unauthorized_NoHeader() throws Exception {
        mockMvc.perform(get("/api/map/regions")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());
    }

    @Test
    public void saveMapRegion_Success() throws Exception {
        String token = "valid-token";
        MapRegionDto dto = new MapRegionDto();
        dto.setProvince("Gangwon-do");
        dto.setCity("Gangneung-si");
        dto.setColor("#A29BFE");
        dto.setColorName("Purple");

        mockMvc.perform(post("/api/map/regions")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated());
    }

    @Test
    public void saveMapRegion_ValidationError() throws Exception {
        String token = "valid-token";
        MapRegionDto dto = new MapRegionDto();
        // Missing fields to trigger validation error
        
        doThrow(new IllegalArgumentException("시/도는 필수입니다."))
                .when(mapRegionService).saveMapRegion(eq(token), eq(dto));

        mockMvc.perform(post("/api/map/regions")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.statusCode").value(400))
                .andExpect(jsonPath("$.message").value("입력값이 올바르지 않습니다."))
                .andExpect(jsonPath("$.errors[0].message").value("시/도는 필수입니다."));
    }

    @Test
    public void saveMapRegion_Unauthorized() throws Exception {
        String token = "invalid-token";
        MapRegionDto dto = new MapRegionDto();
        dto.setProvince("Gangwon-do");
        dto.setCity("Gangneung-si");
        dto.setColor("#A29BFE");
        dto.setColorName("Purple");

        doThrow(new IllegalArgumentException("Invalid Token"))
                .when(mapRegionService).saveMapRegion(eq(token), eq(dto));

        mockMvc.perform(post("/api/map/regions")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("인증이 필요합니다. 로그인해주세요."));
    }
}
