package com.triparchive.trip_archive.service;

import com.triparchive.trip_archive.dto.ColorGroupDto;
import com.triparchive.trip_archive.dto.MapRegionDto;
import com.triparchive.trip_archive.dto.TopRegionDto;
import com.triparchive.trip_archive.entity.MapRegion;
import com.triparchive.trip_archive.entity.User;
import com.triparchive.trip_archive.mapper.MapRegionMapper;
import com.triparchive.trip_archive.mapper.UserMapper;
import com.triparchive.trip_archive.security.JwtTokenProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class MapRegionServiceTest {

    @InjectMocks
    private MapRegionService mapRegionService;

    @Mock
    private MapRegionMapper mapRegionMapper;

    @Mock
    private UserMapper userMapper;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @Test
    public void getMapRegionsByColor_Success() {
        String token = "valid-token";
        String username = "testuser";
        User user = new User();
        user.setUsername(username);

        MapRegion r1 = new MapRegion();
        r1.setProvince("Gangwon-do");
        r1.setCity("Sokcho-si");
        r1.setColor("#FF6B6B");
        r1.setColorName("Coral");

        MapRegion r2 = new MapRegion();
        r2.setProvince("Jeonnam");
        r2.setCity("Yeosu-si");
        r2.setColor("#FF6B6B");
        r2.setColorName("Coral");

        MapRegion r3 = new MapRegion();
        r3.setProvince("Seoul");
        r3.setCity("Gangnam-gu");
        r3.setColor("#FECA57");
        r3.setColorName("Yellow");

        List<MapRegion> regionList = new ArrayList<>();
        regionList.add(r1);
        regionList.add(r2);
        regionList.add(r3);

        when(jwtTokenProvider.validateToken(token)).thenReturn(true);
        when(jwtTokenProvider.getUsername(token)).thenReturn(username);
        when(userMapper.findByUsername(username)).thenReturn(user);
        when(mapRegionMapper.findAllByUsername(username)).thenReturn(regionList);

        List<ColorGroupDto> result = mapRegionService.getMapRegionsByColor(token);

        assertEquals(2, result.size());

        ColorGroupDto coralGroup = result.stream()
                .filter(g -> g.getColor().equals("#FF6B6B"))
                .findFirst()
                .orElse(null);

        assertNotNull(coralGroup);
        assertEquals("Coral", coralGroup.getColorName());
        assertEquals(2, coralGroup.getCount());
        assertEquals(2, coralGroup.getRegions().size());

        // Check sorting (Gangwon-do < Jeonnam)
        assertEquals("Gangwon-do", coralGroup.getRegions().get(0).getProvince());
        assertEquals("Jeonnam", coralGroup.getRegions().get(1).getProvince());
    }

    @Test
    public void getMapRegions_Success() {
        String token = "valid-token";
        String username = "testuser";
        User user = new User();
        user.setUsername(username);

        MapRegion region = new MapRegion();
        region.setProvince("Do");
        region.setCity("Si");
        region.setColor("#000000");
        region.setColorName("Black");

        when(jwtTokenProvider.validateToken(token)).thenReturn(true);
        when(jwtTokenProvider.getUsername(token)).thenReturn(username);
        when(userMapper.findByUsername(username)).thenReturn(user);
        when(mapRegionMapper.findAllByUsername(username)).thenReturn(Collections.singletonList(region));

        List<MapRegionDto> result = mapRegionService.getMapRegions(token);

        assertEquals(1, result.size());
        assertEquals("Do", result.get(0).getProvince());
        assertEquals("Black", result.get(0).getColorName());
    }

    @Test
    public void getMapRegions_InvalidToken() {
        String token = "invalid-token";
        when(jwtTokenProvider.validateToken(token)).thenReturn(false);

        assertThrows(IllegalArgumentException.class, () -> mapRegionService.getMapRegions(token));
    }

    @Test
    public void getMapRegions_UserNotFound() {
        String token = "valid-token";
        String username = "unknown";

        when(jwtTokenProvider.validateToken(token)).thenReturn(true);
        when(jwtTokenProvider.getUsername(token)).thenReturn(username);
        when(userMapper.findByUsername(username)).thenReturn(null);

        assertThrows(IllegalArgumentException.class, () -> mapRegionService.getMapRegions(token));
    }

    @Test
    public void saveMapRegion_Insert_Success() {
        String token = "valid-token";
        String username = "testuser";
        User user = new User();
        user.setUsername(username);

        MapRegionDto dto = new MapRegionDto();
        dto.setProvince("Gangwon-do");
        dto.setCity("Gangneung-si");
        dto.setColor("#FFFFFF");
        dto.setColorName("White");

        when(jwtTokenProvider.validateToken(token)).thenReturn(true);
        when(jwtTokenProvider.getUsername(token)).thenReturn(username);
        when(userMapper.findByUsername(username)).thenReturn(user);
        when(mapRegionMapper.findByUsernameAndProvinceAndCity(username, dto.getProvince(), dto.getCity())).thenReturn(null);

        mapRegionService.saveMapRegion(token, dto);

        verify(mapRegionMapper).insert(eq(username), isNull(), eq(dto.getProvince()), eq(dto.getCity()), eq(dto.getColor()), eq(dto.getColorName()));
        verify(mapRegionMapper, never()).update(anyLong(), any(), anyString(), anyString());
    }

    @Test
    public void saveMapRegion_Update_Success() {
        String token = "valid-token";
        String username = "testuser";
        User user = new User();
        user.setUsername(username);

        MapRegionDto dto = new MapRegionDto();
        dto.setProvince("Gangwon-do");
        dto.setCity("Gangneung-si");
        dto.setColor("#000000");
        dto.setColorName("Black");

        MapRegion existingRegion = new MapRegion();
        existingRegion.setMapId(1L);

        when(jwtTokenProvider.validateToken(token)).thenReturn(true);
        when(jwtTokenProvider.getUsername(token)).thenReturn(username);
        when(userMapper.findByUsername(username)).thenReturn(user);
        when(mapRegionMapper.findByUsernameAndProvinceAndCity(username, dto.getProvince(), dto.getCity())).thenReturn(existingRegion);

        mapRegionService.saveMapRegion(token, dto);

        verify(mapRegionMapper).update(eq(existingRegion.getMapId()), isNull(), eq(dto.getColor()), eq(dto.getColorName()));
        verify(mapRegionMapper, never()).insert(anyString(), any(), anyString(), anyString(), anyString(), anyString());
        assertEquals("#000000", existingRegion.getColor());
    }

    @Test
    public void saveMapRegion_Validation_MissingProvince() {
        String token = "valid-token";
        String username = "testuser";
        User user = new User();
        user.setUsername(username);

        MapRegionDto dto = new MapRegionDto();
        dto.setCity("Gangneung-si");
        dto.setColor("#FFFFFF");
        dto.setColorName("White");

        when(jwtTokenProvider.validateToken(token)).thenReturn(true);
        when(jwtTokenProvider.getUsername(token)).thenReturn(username);
        when(userMapper.findByUsername(username)).thenReturn(user);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> mapRegionService.saveMapRegion(token, dto));
        assertEquals("시/도는 필수입니다.", exception.getMessage());
    }

    @Test
    public void saveMapRegion_Validation_InvalidColor() {
        String token = "valid-token";
        String username = "testuser";
        User user = new User();
        user.setUsername(username);

        MapRegionDto dto = new MapRegionDto();
        dto.setProvince("Do");
        dto.setCity("Si");
        dto.setColor("invalid-hex");
        dto.setColorName("Color");

        when(jwtTokenProvider.validateToken(token)).thenReturn(true);
        when(jwtTokenProvider.getUsername(token)).thenReturn(username);
        when(userMapper.findByUsername(username)).thenReturn(user);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> mapRegionService.saveMapRegion(token, dto));
        assertEquals("색상은 올바른 HEX 형식이어야 합니다.", exception.getMessage());
    }

    @Test
    public void getTopRegions_Success() {
        String token = "valid-token";
        String username = "testuser";
        User user = new User();
        user.setUsername(username);

        TopRegionDto topRegion1 = new TopRegionDto();
        topRegion1.setProvince("Gangwon-do");
        topRegion1.setCity("Goseong-gun");
        topRegion1.setVisitCount(5);

        TopRegionDto topRegion2 = new TopRegionDto();
        topRegion2.setProvince("Seoul");
        topRegion2.setCity("Gangnam-gu");
        topRegion2.setVisitCount(3);

        List<TopRegionDto> mockList = new ArrayList<>();
        mockList.add(topRegion1);
        mockList.add(topRegion2);

        when(jwtTokenProvider.validateToken(token)).thenReturn(true);
        when(jwtTokenProvider.getUsername(token)).thenReturn(username);
        when(userMapper.findByUsername(username)).thenReturn(user);

        List<TopRegionDto> result = mapRegionService.getTopRegions(token);

        assertEquals(2, result.size());
        assertEquals(1, result.get(0).getRank());
        assertEquals(2, result.get(1).getRank());
        assertEquals("Goseong-gun", result.get(0).getCity());
    }
}