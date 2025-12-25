package com.triparchive.trip_archive.controller;

import com.triparchive.trip_archive.dto.TripCreateRequestDto;
import com.triparchive.trip_archive.dto.TripJoinRequestDto;
import com.triparchive.trip_archive.dto.TripUpdateRequestDto;
import com.triparchive.trip_archive.dto.TripCreateResponseDto;
import com.triparchive.trip_archive.dto.TripDetailResponseDto;
import com.triparchive.trip_archive.dto.TripListResponseDto;
import com.triparchive.trip_archive.dto.TripSummaryDto;
import com.triparchive.trip_archive.dto.TripItineraryResponseDto;
import com.triparchive.trip_archive.dto.ItineraryConfirmRequestDto;
import com.triparchive.trip_archive.service.TripService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class TripController {

    private final TripService tripService;

    @GetMapping("/trips")
    public ResponseEntity<?> getTrips(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token,
            @RequestParam(value = "status", defaultValue = "all") String status,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size) {
        if (token == null || !token.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
        }
        String accessToken = token.substring(7);

        try {
            TripListResponseDto tripList = tripService.getMyTrips(accessToken, status, page, size);

            Map<String, Object> response = new HashMap<>();
            response.put("message", "여행 목록 조회에 성공하였습니다.");
            response.put("data", tripList);

            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            if (e.getMessage().equals("Invalid Token") || e.getMessage().equals("User not found")) {
                return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
            }
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @GetMapping("/trips/{tripId}")
    public ResponseEntity<?> getTripDetails(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token,
            @PathVariable Long tripId) {
        if (token == null || !token.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
        }
        String accessToken = token.substring(7);

        try {
            TripDetailResponseDto tripDetails = tripService.getTripDetails(accessToken, tripId);

            Map<String, Object> response = new HashMap<>();
            response.put("message", "여행 상세 조회에 성공하였습니다.");
            response.put("data", tripDetails);

            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            if (e.getMessage().equals("Invalid Token") || e.getMessage().equals("User not found")) {
                return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
            }
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        } catch (SecurityException e) {
            return ResponseEntity.status(403).body(Map.of("statusCode", 403, "message", e.getMessage()));
        }
    }

    @GetMapping("/users/trips/summary")
    public ResponseEntity<?> getTripSummaries(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token) {
        if (token == null || !token.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
        }
        String accessToken = token.substring(7);

        try {
            List<TripSummaryDto> trips = tripService.getTripSummaries(accessToken);

            Map<String, Object> response = new HashMap<>();
            response.put("message", "내 여행 목록 조회에 성공했습니다.");
            response.put("data", trips);

            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            if (e.getMessage().equals("Invalid Token") || e.getMessage().equals("User not found")) {
                return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
            }
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @PostMapping("/trips")
    public ResponseEntity<?> createTrip(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token,
            @RequestBody TripCreateRequestDto requestDto) {
        if (token == null || !token.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
        }
        String accessToken = token.substring(7);

        try {
            TripCreateResponseDto newItem = tripService.createTrip(accessToken, requestDto);

            Map<String, Object> response = new HashMap<>();
            response.put("statusCode", 201);
            response.put("message", "여행이 성공적으로 생성되었습니다.");
            response.put("data", newItem);

            return ResponseEntity.status(201).body(response);
        } catch (IllegalArgumentException e) {
            if (e.getMessage().equals("Invalid Token") || e.getMessage().equals("User not found")) {
                return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
            }
            return ResponseEntity.status(400).body(Map.of("statusCode", 400, "message", e.getMessage()));
        }
    }

    @PatchMapping("/trips/{tripId}")
    public ResponseEntity<?> updateTrip(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token,
            @PathVariable Long tripId,
            @RequestBody TripUpdateRequestDto requestDto) {
        if (token == null || !token.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
        }
        String accessToken = token.substring(7);

        try {
            tripService.updateTrip(accessToken, tripId, requestDto);
            return ResponseEntity.noContent().build();
        } catch (IllegalArgumentException e) {
            if (e.getMessage().equals("Invalid Token") || e.getMessage().equals("User not found")) {
                return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
            }
            return ResponseEntity.status(400).body(Map.of("statusCode", 400, "message", e.getMessage()));
        } catch (SecurityException e) {
            return ResponseEntity.status(403).body(Map.of("statusCode", 403, "message", e.getMessage()));
        }
    }

    @DeleteMapping("/trips/{tripId}")
    public ResponseEntity<?> deleteTrip(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token,
            @PathVariable Long tripId) {
        if (token == null || !token.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
        }
        String accessToken = token.substring(7);

        try {
            tripService.deleteTrip(accessToken, tripId);
            return ResponseEntity.noContent().build();
        } catch (IllegalArgumentException e) {
            if (e.getMessage().equals("Invalid Token") || e.getMessage().equals("User not found")) {
                return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
            }
            return ResponseEntity.status(400).body(Map.of("statusCode", 400, "message", e.getMessage()));
        } catch (SecurityException e) {
            return ResponseEntity.status(403).body(Map.of("statusCode", 403, "message", e.getMessage()));
        }
    }

    @PostMapping("/trips/join")
    public ResponseEntity<?> joinTrip(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token,
            @RequestBody TripJoinRequestDto requestDto) {
        if (token == null || !token.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
        }
        String accessToken = token.substring(7);

        try {
            tripService.joinTrip(accessToken, requestDto.getInviteCode());
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException e) {
            if (e.getMessage().equals("Invalid Token") || e.getMessage().equals("User not found")) {
                return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
            }
            return ResponseEntity.badRequest().body(Map.of("statusCode", 400, "message", e.getMessage()));
        } catch (IllegalStateException e) {
            // Already member
            return ResponseEntity.badRequest().body(Map.of("statusCode", 400, "message", e.getMessage()));
        }
    }

    @GetMapping("/trips/{tripId}/itinerary")
    public ResponseEntity<?> getTripItinerary(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token,
            @PathVariable Long tripId) {
        if (token == null || !token.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
        }
        String accessToken = token.substring(7);

        try {
            TripItineraryResponseDto itinerary = tripService.getTripItinerary(accessToken, tripId);

            Map<String, Object> response = new HashMap<>();
            response.put("message", "일정 조회에 성공하였습니다.");
            response.put("data", itinerary);

            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            if (e.getMessage().equals("Invalid Token") || e.getMessage().equals("User not found")) {
                return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
            }
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        } catch (SecurityException e) {
            return ResponseEntity.status(403).body(Map.of("statusCode", 403, "message", e.getMessage()));
        }
    }

    @PostMapping("/trips/{tripId}/confirm")
    public ResponseEntity<?> confirmItinerary(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token,
            @PathVariable Long tripId,
            @RequestBody ItineraryConfirmRequestDto requestDto) {
        if (token == null || !token.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
        }
        String accessToken = token.substring(7);

        try {
            tripService.confirmItinerary(accessToken, tripId, requestDto);
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException e) {
            if (e.getMessage().equals("Invalid Token") || e.getMessage().equals("User not found")) {
                return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
            }
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        } catch (SecurityException e) {
            return ResponseEntity.status(403).body(Map.of("statusCode", 403, "message", e.getMessage()));
        }
    }

    @GetMapping("/trips/{tripId}/visits/{placeId}/reviews")
    public ResponseEntity<?> getPlaceReviews(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token,
            @PathVariable Long tripId,
            @PathVariable String placeId) {
        if (token == null || !token.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
        }
        String accessToken = token.substring(7);

        try {
            com.triparchive.trip_archive.dto.PlaceReviewStatsResponseDto response = tripService
                    .getPlaceReviews(accessToken, tripId, placeId);
            return ResponseEntity.ok(Map.of("message", "장소 리뷰 조회에 성공하였습니다.", "data", response));
        } catch (IllegalArgumentException e) {
            if (e.getMessage().equals("Invalid Token")) {
                return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
            }
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));

        } catch (com.triparchive.trip_archive.exception.ReviewNotFoundException e) {
            return ResponseEntity.status(404).body(Map.of("statusCode", 404, "message", e.getMessage()));
        }
    }

    @PostMapping("/trips/{tripId}/places/{itemId}/visit-status")
    public ResponseEntity<?> toggleVisitStatus(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token,
            @PathVariable Long tripId,
            @PathVariable Long itemId) {
        if (token == null || !token.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
        }
        String accessToken = token.substring(7);

        try {
            tripService.toggleVisitStatus(accessToken, tripId, itemId);
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException e) {
            if (e.getMessage().equals("Invalid Token")) {
                return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
            }
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        } catch (SecurityException e) {
            return ResponseEntity.status(403).body(Map.of("statusCode", 403, "message", e.getMessage()));
        }
    }
}
