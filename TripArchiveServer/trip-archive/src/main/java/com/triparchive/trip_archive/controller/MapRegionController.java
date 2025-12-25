package com.triparchive.trip_archive.controller;

import com.triparchive.trip_archive.dto.ColorGroupDto;
import com.triparchive.trip_archive.dto.MapRegionDto;
import com.triparchive.trip_archive.dto.RecentRegionDto;
import com.triparchive.trip_archive.dto.TopRegionDto;
import com.triparchive.trip_archive.dto.TripMapResponseDto;
import com.triparchive.trip_archive.service.MapRegionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/map")
@RequiredArgsConstructor
public class MapRegionController {

    private final MapRegionService mapRegionService;

    @GetMapping("/regions/{tripId}")
    public ResponseEntity<?> getTripMapData(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token,
            @PathVariable Long tripId) {
        if (token == null || !token.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
        }
        String accessToken = token.substring(7);

        try {
            TripMapResponseDto response = mapRegionService.getTripMapData(accessToken, tripId);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            if (e.getMessage().equals("Invalid Token") || e.getMessage().equals("User not found")) {
                return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
            }
            if (e.getMessage().equals("Trip not found")) {
                 return ResponseEntity.status(404).body(Map.of("message", "여행을 찾을 수 없습니다."));
            }
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @GetMapping("/regions")
    public ResponseEntity<?> getMapRegions(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token) {
        if (token == null || !token.startsWith("Bearer ")) {
            return ResponseEntity.status(401).build();
        }
        String accessToken = token.substring(7);

        try {
            List<MapRegionDto> regions = mapRegionService.getMapRegions(accessToken);
            
            Map<String, Object> data = new HashMap<>();
            data.put("regions", regions);

            Map<String, Object> response = new HashMap<>();
            response.put("message", "지도 색칠 데이터 조회에 성공하였습니다.");
            response.put("data", data);

            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            if (e.getMessage().equals("Invalid Token") || e.getMessage().equals("User not found")) {
                return ResponseEntity.status(401).build();
            }
            throw e;
        }
    }

    @GetMapping("/regions/by-color")
    public ResponseEntity<?> getMapRegionsByColor(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token) {
        if (token == null || !token.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
        }
        String accessToken = token.substring(7);

        try {
            List<ColorGroupDto> colorGroups = mapRegionService.getMapRegionsByColor(accessToken);

            Map<String, Object> data = new HashMap<>();
            data.put("colorGroups", colorGroups);

            Map<String, Object> response = new HashMap<>();
            response.put("message", "색상별 지역 조회에 성공하였습니다.");
            response.put("data", data);

            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            if (e.getMessage().equals("Invalid Token") || e.getMessage().equals("User not found")) {
                return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
            }
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @GetMapping("/regions/top")
    public ResponseEntity<?> getTopRegions(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token) {
        if (token == null || !token.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
        }
        String accessToken = token.substring(7);

        try {
            List<TopRegionDto> topRegions = mapRegionService.getTopRegions(accessToken);

            Map<String, Object> data = new HashMap<>();
            data.put("topRegions", topRegions);

            Map<String, Object> response = new HashMap<>();
            response.put("message", "TOP 지역 조회에 성공하였습니다.");
            response.put("data", data);

            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            if (e.getMessage().equals("Invalid Token") || e.getMessage().equals("User not found")) {
                return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
            }
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @GetMapping("/regions/recent")
    public ResponseEntity<?> getRecentRegions(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token) {
        if (token == null || !token.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
        }
        String accessToken = token.substring(7);

        try {
            List<RecentRegionDto> recentRegions = mapRegionService.getRecentRegions(accessToken);

            Map<String, Object> data = new HashMap<>();
            data.put("recentRegions", recentRegions);

            Map<String, Object> response = new HashMap<>();
            response.put("message", "최근 색칠한 지역 조회에 성공하였습니다.");
            response.put("data", data);

            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            if (e.getMessage().equals("Invalid Token") || e.getMessage().equals("User not found")) {
                return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
            }
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @PostMapping("/regions")
    public ResponseEntity<?> saveMapRegion(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token,
            @RequestBody MapRegionDto mapRegionDto) {
        
        if (token == null || !token.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
        }
        String accessToken = token.substring(7);

        try {
            mapRegionService.saveMapRegion(accessToken, mapRegionDto);
            return ResponseEntity.status(201).build();
        } catch (IllegalArgumentException e) {
            if (e.getMessage().equals("Invalid Token") || e.getMessage().equals("User not found")) {
                return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
            }
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("statusCode", 400);
            errorResponse.put("message", "입력값이 올바르지 않습니다.");
            
            Map<String, String> errorDetail = new HashMap<>();
            errorDetail.put("message", e.getMessage());
            errorResponse.put("errors", List.of(errorDetail)); 
            
            return ResponseEntity.badRequest().body(errorResponse);
        } catch (Exception e) {
            System.err.println("[MapRegionController] 500 Error: " + e.getMessage());
            e.printStackTrace();
            
            java.io.StringWriter sw = new java.io.StringWriter();
            java.io.PrintWriter pw = new java.io.PrintWriter(sw);
            e.printStackTrace(pw);
            String stackTrace = sw.toString();
            
            return ResponseEntity.status(500).body(Map.of(
                "message", "Internal Server Error: " + e.getMessage(),
                "stackTrace", stackTrace
            ));
        }
    }
}