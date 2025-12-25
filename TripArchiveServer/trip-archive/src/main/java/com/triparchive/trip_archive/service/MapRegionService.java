package com.triparchive.trip_archive.service;

import com.triparchive.trip_archive.dto.ColorGroupDto;
import com.triparchive.trip_archive.dto.MapRegionDto;
import com.triparchive.trip_archive.dto.MapStatisticsDto;
import com.triparchive.trip_archive.dto.RecentRegionDto;
import com.triparchive.trip_archive.dto.RegionSimpleDto;
import com.triparchive.trip_archive.dto.TopRegionDto;
import com.triparchive.trip_archive.dto.TripMapDataDto;
import com.triparchive.trip_archive.dto.TripMapResponseDto;
import com.triparchive.trip_archive.entity.MapRegion;
import com.triparchive.trip_archive.entity.Trip;
import com.triparchive.trip_archive.entity.User;
import com.triparchive.trip_archive.mapper.MapRegionMapper;
import com.triparchive.trip_archive.mapper.ReviewMapper;
import com.triparchive.trip_archive.mapper.TripMapper;
import com.triparchive.trip_archive.mapper.UserMapper;
import com.triparchive.trip_archive.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MapRegionService {

    private final MapRegionMapper mapRegionMapper;
    private final UserMapper userMapper;
    private final ReviewMapper reviewMapper;
    private final TripMapper tripMapper;
    private final JwtTokenProvider jwtTokenProvider;

    @Transactional(readOnly = true)
    public TripMapResponseDto getTripMapData(String token, Long tripId) {
        if (!jwtTokenProvider.validateToken(token)) {
            throw new IllegalArgumentException("Invalid Token");
        }
        
        // Ensure trip exists
        Trip trip = tripMapper.findById(tripId);
        if (trip == null) {
            throw new IllegalArgumentException("Trip not found");
        }

        // Get regions
        List<MapRegion> regions = mapRegionMapper.findAllByTripId(tripId);
        List<MapRegionDto> regionDtos = regions.stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());

        // Get statistics
        MapStatisticsDto statistics = reviewMapper.findTripStatistics(tripId);
        // Handle null if no reviews
        if (statistics == null) {
            statistics = MapStatisticsDto.builder()
                    .reviewCount(0)
                    .placeCount(0)
                    .regionCount(0)
                    .build();
        }

        TripMapDataDto data = TripMapDataDto.builder()
                .tripId(tripId)
                .regions(regionDtos)
                .statistics(statistics)
                .build();

        return TripMapResponseDto.builder()
                .message("지도 색칠 데이터 조회에 성공하였습니다.")
                .data(data)
                .build();
    }

    @Transactional(readOnly = true)
    public List<ColorGroupDto> getMapRegionsByColor(String token) {
        if (!jwtTokenProvider.validateToken(token)) {
            throw new IllegalArgumentException("Invalid Token");
        }

        String username = jwtTokenProvider.getUsername(token);
        User user = userMapper.findByUsername(username);
        if (user == null) {
            throw new IllegalArgumentException("User not found");
        }

        List<MapRegion> regions = mapRegionMapper.findAllByUsername(username);

        Map<String, List<MapRegion>> grouped = regions.stream()
                .collect(Collectors.groupingBy(MapRegion::getColor));

        List<ColorGroupDto> result = new ArrayList<>();

        for (Map.Entry<String, List<MapRegion>> entry : grouped.entrySet()) {
            String color = entry.getKey();
            List<MapRegion> regionList = entry.getValue();

            if (regionList.isEmpty()) continue;

            String colorName = regionList.get(0).getColorName();

            List<RegionSimpleDto> regionDtos = regionList.stream()
                    .map(r -> new RegionSimpleDto(r.getProvince(), r.getCity()))
                    .sorted(Comparator.comparing(RegionSimpleDto::getProvince)
                            .thenComparing(RegionSimpleDto::getCity))
                    .collect(Collectors.toList());

            ColorGroupDto groupDto = ColorGroupDto.builder()
                    .color(color)
                    .colorName(colorName)
                    .regions(regionDtos)
                    .count(regionDtos.size())
                    .build();

            result.add(groupDto);
        }

        return result;
    }

    @Transactional(readOnly = true)
    public List<MapRegionDto> getMapRegions(String token) {
        if (!jwtTokenProvider.validateToken(token)) {
            throw new IllegalArgumentException("Invalid Token");
        }

        String username = jwtTokenProvider.getUsername(token);
        User user = userMapper.findByUsername(username);
        if (user == null) {
            throw new IllegalArgumentException("User not found");
        }

        List<MapRegion> regions = mapRegionMapper.findAllByUsername(username);

        return regions.stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    private MapRegionDto convertToDto(MapRegion region) {
        MapRegionDto dto = new MapRegionDto();
        dto.setProvince(region.getProvince());
        dto.setCity(region.getCity());
        dto.setColor(region.getColor());
        dto.setColorName(region.getColorName());
        return dto;
    }

    @Transactional
    public void saveMapRegion(String token, MapRegionDto dto) {
        if (!jwtTokenProvider.validateToken(token)) {
            throw new IllegalArgumentException("Invalid Token");
        }

        String username = jwtTokenProvider.getUsername(token);
        User user = userMapper.findByUsername(username);
        if (user == null) {
            throw new IllegalArgumentException("User not found");
        }

        // Default to Blue if tripId is present and color is missing (optional safety check)
        if (dto.getTripId() != null && (dto.getColor() == null || dto.getColor().isEmpty())) {
            dto.setColor("#54A0FF");
            dto.setColorName("Blue");
        }
        
        validateMapRegionDto(dto);

        // #E8E8E8(Reset) 색상이면 기존 데이터 삭제 후 종료
        if ("#E8E8E8".equalsIgnoreCase(dto.getColor())) {
            MapRegion existing;
            if (dto.getTripId() != null) {
                existing = mapRegionMapper.findByTripIdAndProvinceAndCity(dto.getTripId(), dto.getProvince(), dto.getCity());
                // 팀 지도의 경우도 개인 데이터가 있을 수 있으므로 체크 (필요시)
            } else {
                existing = mapRegionMapper.findByUsernameAndProvinceAndCity(username, dto.getProvince(), dto.getCity());
            }

            if (existing != null) {
                mapRegionMapper.delete(existing.getMapId());
            }
            return;
        }

        MapRegion existingRegion;
        if (dto.getTripId() != null) {
            existingRegion = mapRegionMapper.findByTripIdAndProvinceAndCity(dto.getTripId(), dto.getProvince(), dto.getCity());
            
            // Fallback: Check for any existing record for this user/region (regardless of tripId)
            // This prevents DuplicateKeyException since (username, province, city) is unique
            if (existingRegion == null) {
                existingRegion = mapRegionMapper.findByUsernameAndProvinceAndCity(username, dto.getProvince(), dto.getCity());
            }
        } else {
            existingRegion = mapRegionMapper.findByUsernameAndProvinceAndCity(username, dto.getProvince(), dto.getCity());
        }

        if (existingRegion != null) {
            System.out.println("[MapRegionService] updating existing region ID: " + existingRegion.getMapId() + ", tripId: " + dto.getTripId());
            mapRegionMapper.update(existingRegion.getMapId(), dto.getTripId(), dto.getColor(), dto.getColorName());
        } else {
            System.out.println("[MapRegionService] inserting new region for tripId: " + dto.getTripId());
            mapRegionMapper.insert(username, dto.getTripId(), dto.getProvince(), dto.getCity(), dto.getColor(), dto.getColorName());
        }
    }

    private void validateMapRegionDto(MapRegionDto dto) {
        if (dto.getProvince() == null || dto.getProvince().trim().isEmpty()) {
            throw new IllegalArgumentException("시/도는 필수입니다.");
        }
        if (dto.getCity() == null || dto.getCity().trim().isEmpty()) {
            throw new IllegalArgumentException("시/군/구는 필수입니다.");
        }
        if (dto.getColor() == null || !dto.getColor().matches("^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{3})$")) {
            throw new IllegalArgumentException("색상은 올바른 HEX 형식이어야 합니다.");
        }
        if (dto.getColorName() == null || dto.getColorName().trim().isEmpty()) {
            throw new IllegalArgumentException("색상 이름은 필수입니다.");
        }
    }

    @Transactional(readOnly = true)
    public List<TopRegionDto> getTopRegions(String token) {
        if (!jwtTokenProvider.validateToken(token)) {
            throw new IllegalArgumentException("Invalid Token");
        }

        // Even for global stats, we validate the user exists to ensure only valid users access this
        String username = jwtTokenProvider.getUsername(token);
        User user = userMapper.findByUsername(username);
        if (user == null) {
            throw new IllegalArgumentException("User not found");
        }

        List<TopRegionDto> topRegions = mapRegionMapper.findTopRegions(5);
        
        for (int i = 0; i < topRegions.size(); i++) {
            topRegions.get(i).setRank(i + 1);
        }

        return topRegions;
    }

    @Transactional(readOnly = true)
    public List<RecentRegionDto> getRecentRegions(String token) {
        if (!jwtTokenProvider.validateToken(token)) {
            throw new IllegalArgumentException("Invalid Token");
        }

        String username = jwtTokenProvider.getUsername(token);
        User user = userMapper.findByUsername(username);
        if (user == null) {
            throw new IllegalArgumentException("User not found");
        }

        List<MapRegion> regions = mapRegionMapper.findRecentByUsername(username);

        return regions.stream()
                .map(this::convertToRecentDto)
                .collect(Collectors.toList());
    }

    private RecentRegionDto convertToRecentDto(MapRegion region) {
        RecentRegionDto dto = new RecentRegionDto();
        dto.setProvince(region.getProvince());
        dto.setCity(region.getCity());
        dto.setColor(region.getColor());
        dto.setColorName(region.getColorName());
        dto.setColoredAt(region.getUpdatedAt().toString());
        dto.setTripId(region.getTripId());
        return dto;
    }
}