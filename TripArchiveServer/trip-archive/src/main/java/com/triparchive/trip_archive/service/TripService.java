package com.triparchive.trip_archive.service;

import com.triparchive.trip_archive.dto.TripCreateRequestDto;
import com.triparchive.trip_archive.dto.TripUpdateRequestDto;
import com.triparchive.trip_archive.dto.TripCreateResponseDto;
import com.triparchive.trip_archive.dto.TripCreateResponseDto;
import com.triparchive.trip_archive.dto.TripDetailResponseDto;
import com.triparchive.trip_archive.dto.TripListResponseDto;
import com.triparchive.trip_archive.dto.TripMemberDto;
import com.triparchive.trip_archive.dto.TripResponseDto;
import com.triparchive.trip_archive.dto.TripSummaryDto;
import com.triparchive.trip_archive.entity.Trip;
import com.triparchive.trip_archive.entity.User;
import com.triparchive.trip_archive.mapper.TripMapper;
import com.triparchive.trip_archive.mapper.UserMapper;
import com.triparchive.trip_archive.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.UUID;
import java.util.Map;
import com.triparchive.trip_archive.dto.ItineraryItemDto;
import com.triparchive.trip_archive.dto.ItineraryConfirmRequestDto;
import com.triparchive.trip_archive.entity.ItineraryItem;
import com.triparchive.trip_archive.dto.TripItineraryResponseDto;

@Service
@RequiredArgsConstructor
public class TripService {

    private final TripMapper tripMapper;
    private final UserMapper userMapper;
    private final com.triparchive.trip_archive.mapper.ReviewMapper reviewMapper;
    private final JwtTokenProvider jwtTokenProvider;

    @Transactional(readOnly = true)
    public List<TripSummaryDto> getTripSummaries(String token) {
        if (!jwtTokenProvider.validateToken(token)) {
            throw new IllegalArgumentException("Invalid Token");
        }

        String username = jwtTokenProvider.getUsername(token);
        User user = userMapper.findByUsername(username);
        if (user == null) {
            throw new IllegalArgumentException("User not found");
        }

        return tripMapper.selectTripSummariesByUsername(username);
    }

    @Transactional(readOnly = true)
    public TripListResponseDto getMyTrips(String token, String status, int page, int size) {
        if (!jwtTokenProvider.validateToken(token)) {
            throw new IllegalArgumentException("Invalid Token");
        }
        String username = jwtTokenProvider.getUsername(token);

        int offset = (page - 1) * size;

        List<TripResponseDto> trips = tripMapper.selectTripsByUserId(username, status, offset, size);

        for (TripResponseDto trip : trips) {
            List<TripMemberDto> members = tripMapper.selectTripMembers(trip.getTripId());
            members.forEach(m -> {
                m.setRole(m.getUsername().equals(trip.getCreatorUsername()) ? "creator" : "member");
                m.setColor("#FF6B6B"); // Placeholder
            });
            trip.setMembers(members);
        }

        long totalItems = tripMapper.countTripsByUserId(username, status);
        int totalPages = (int) Math.ceil((double) totalItems / size);

        TripListResponseDto.PaginationDto pagination = TripListResponseDto.PaginationDto.builder()
                .currentPage(page)
                .totalPages(totalPages)
                .totalItems(totalItems)
                .pageSize(size)
                .build();

        return TripListResponseDto.builder()
                .trips(trips)
                .pagination(pagination)
                .build();
    }

    @Transactional
    public TripCreateResponseDto createTrip(String token, TripCreateRequestDto requestDto) {
        if (!jwtTokenProvider.validateToken(token)) {
            throw new IllegalArgumentException("Invalid Token");
        }
        String username = jwtTokenProvider.getUsername(token);
        User user = userMapper.findByUsername(username);
        if (user == null) {
            throw new IllegalArgumentException("User not found");
        }

        // Validate Date
        LocalDate start;
        LocalDate end;
        try {
            start = LocalDate.parse(requestDto.getStartDate());
            end = LocalDate.parse(requestDto.getEndDate());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Invalid date format. Please use YYYY-MM-DD.");
        }

        if (end.isBefore(start)) {
            throw new IllegalArgumentException("종료 날짜는 시작 날짜 이후여야 합니다.");
        }

        // Generate Invite Code
        String inviteCode = UUID.randomUUID().toString();

        Trip trip = new Trip();
        trip.setUsername(username);
        trip.setTitle(requestDto.getTitle());
        trip.setStartDate(start);
        trip.setEndDate(end);
        trip.setDescription(requestDto.getDescription());
        trip.setInviteCode(inviteCode);
        trip.setCreatedAt(LocalDateTime.now());

        tripMapper.insertTrip(trip);
        tripMapper.insertTripMember(trip.getTripId(), username);

        return TripCreateResponseDto.builder()
                .tripId(trip.getTripId())
                .title(trip.getTitle())
                .inviteCode(trip.getInviteCode())
                .createdAt(trip.getCreatedAt())
                .build();
    }

    @Transactional(readOnly = true)
    public TripDetailResponseDto getTripDetails(String token, Long tripId) {
        if (!jwtTokenProvider.validateToken(token)) {
            throw new IllegalArgumentException("Invalid Token");
        }
        String username = jwtTokenProvider.getUsername(token);

        Trip trip = tripMapper.findById(tripId);
        if (trip == null) {
            throw new IllegalArgumentException("Trip not found");
        }

        List<TripMemberDto> members = tripMapper.selectTripMembers(tripId);
        boolean isMember = members.stream().anyMatch(m -> m.getUsername().equals(username));

        if (!isMember) {
            throw new SecurityException("이 여행에 접근할 권한이 없습니다."); // Controller should handle this as 403
        }

        int duration = (int) (trip.getEndDate().toEpochDay() - trip.getStartDate().toEpochDay()) + 1;

        members.forEach(m -> {
            m.setRole(m.getUsername().equals(trip.getUsername()) ? "creator" : "member");
            m.setColor("#FF6B6B"); // Placeholder
        });

        return TripDetailResponseDto.builder()
                .tripId(trip.getTripId())
                .title(trip.getTitle())
                .description(trip.getDescription())
                .startDate(trip.getStartDate())
                .endDate(trip.getEndDate())
                .tripDuration(duration)
                .inviteCode(trip.getInviteCode())
                .createdAt(trip.getCreatedAt())
                .members(members)
                .build();
    }

    @Transactional
    public void updateTrip(String token, Long tripId, TripUpdateRequestDto requestDto) {
        if (!jwtTokenProvider.validateToken(token)) {
            throw new IllegalArgumentException("Invalid Token");
        }
        String username = jwtTokenProvider.getUsername(token);

        Trip trip = tripMapper.findById(tripId);
        if (trip == null) {
            throw new IllegalArgumentException("Trip not found");
        }

        if (!trip.getUsername().equals(username)) {
            throw new SecurityException("여행을 수정할 권한이 없습니다.");
        }

        // Date Validation Logic
        LocalDate newStartDate = trip.getStartDate();
        LocalDate newEndDate = trip.getEndDate();

        if (requestDto.getStartDate() != null) {
            try {
                newStartDate = LocalDate.parse(requestDto.getStartDate());
            } catch (DateTimeParseException e) {
                throw new IllegalArgumentException("Invalid start date format. Please use YYYY-MM-DD.");
            }
        }

        if (requestDto.getEndDate() != null) {
            try {
                newEndDate = LocalDate.parse(requestDto.getEndDate());
            } catch (DateTimeParseException e) {
                throw new IllegalArgumentException("Invalid end date format. Please use YYYY-MM-DD.");
            }
        }

        if (newEndDate.isBefore(newStartDate)) {
            throw new IllegalArgumentException("종료 날짜는 시작 날짜 이후여야 합니다.");
        }

        // Apply updates
        if (requestDto.getTitle() != null) {
            trip.setTitle(requestDto.getTitle());
        }
        if (requestDto.getDescription() != null) {
            trip.setDescription(requestDto.getDescription());
        }
        trip.setStartDate(newStartDate);
        trip.setEndDate(newEndDate);
        trip.setUpdatedAt(LocalDateTime.now());

        tripMapper.updateTrip(trip);
    }

    @Transactional
    public void deleteTrip(String token, Long tripId) {
        if (!jwtTokenProvider.validateToken(token)) {
            throw new IllegalArgumentException("Invalid Token");
        }
        String username = jwtTokenProvider.getUsername(token);

        Trip trip = tripMapper.findById(tripId);
        if (trip == null) {
            throw new IllegalArgumentException("Trip not found");
        }

        if (!trip.getUsername().equals(username)) {
            throw new SecurityException("여행을 삭제할 권한이 없습니다.");
        }

        tripMapper.deleteTrip(tripId);
    }

    @Transactional
    public void joinTrip(String token, String inviteCode) {
        if (!jwtTokenProvider.validateToken(token)) {
            throw new IllegalArgumentException("Invalid Token");
        }
        String username = jwtTokenProvider.getUsername(token);

        Trip trip = tripMapper.findByInviteCode(inviteCode);
        if (trip == null) {
            throw new IllegalArgumentException("존재하지 않는 여행입니다.");
        }

        if (!trip.getInviteCode().equals(inviteCode)) {
            throw new IllegalArgumentException("초대 코드가 일치하지 않습니다.");
        }
        Long tripId = trip.getTripId();
        // Check if already a member
        List<TripMemberDto> members = tripMapper.selectTripMembers(tripId);
        boolean isMember = members.stream().anyMatch(m -> m.getUsername().equals(username));
        if (isMember) {
            throw new IllegalStateException("이미 참여 중인 여행입니다.");
        }

        tripMapper.insertTripMember(tripId, username);
    }

    @Transactional(readOnly = true)
    public TripItineraryResponseDto getTripItinerary(String token, Long tripId) {
        if (!jwtTokenProvider.validateToken(token)) {
            throw new IllegalArgumentException("Invalid Token");
        }
        String username = jwtTokenProvider.getUsername(token);

        Trip trip = tripMapper.findById(tripId);
        if (trip == null) {
            throw new IllegalArgumentException("Trip not found");
        }

        List<TripMemberDto> members = tripMapper.selectTripMembers(tripId);
        boolean isMember = members.stream().anyMatch(m -> m.getUsername().equals(username));

        if (!isMember) {
            throw new SecurityException("이 여행에 접근할 권한이 없습니다.");
        }

        List<ItineraryItemDto> items = tripMapper.selectItineraryItems(tripId);

        Map<Integer, List<ItineraryItemDto>> itineraryMap = items.stream()
                .collect(java.util.stream.Collectors.groupingBy(ItineraryItemDto::getDayNumber));

        return TripItineraryResponseDto.builder()
                .tripId(tripId)
                .itinerary(itineraryMap)
                .build();
    }

    @Transactional
    public void confirmItinerary(String token, Long tripId, ItineraryConfirmRequestDto requestDto) {
        if (!jwtTokenProvider.validateToken(token)) {
            throw new IllegalArgumentException("Invalid Token");
        }
        String username = jwtTokenProvider.getUsername(token);

        Trip trip = tripMapper.findById(tripId);
        if (trip == null) {
            throw new IllegalArgumentException("Trip not found");
        }

        List<TripMemberDto> members = tripMapper.selectTripMembers(tripId);
        boolean isMember = members.stream().anyMatch(m -> m.getUsername().equals(username));

        if (!isMember) {
            throw new SecurityException("이 여행에 접근할 권한이 없습니다.");
        }

        // 1. Delete all existing items
        tripMapper.deleteAllItineraryItems(tripId);

        // 2. Flatten and prepare new items
        List<ItineraryItem> newItems = new java.util.ArrayList<>();
        if (requestDto.getItinerary() != null) {
            requestDto.getItinerary().forEach((day, items) -> {
                if (items != null) {
                    items.forEach(itemDto -> {
                        ItineraryItem item = ItineraryItem.builder()
                                .tripId(tripId)
                                .dayNumber(day)
                                .orderIndex(itemDto.getOrder())
                                .placeName(itemDto.getPlace_name())
                                .placeId(itemDto.getPlaceId())
                                .address(itemDto.getAddress())
                                .lat(itemDto.getLat())
                                .lng(itemDto.getLng())
                                .category(itemDto.getCategory())
                                .isVisited(false)
                                .username(itemDto.getAddedBy() != null ? itemDto.getAddedBy().getUsername() : username)
                                .createdAt(itemDto.getAddedAt() != null ? itemDto.getAddedAt() : LocalDateTime.now())
                                .build();
                        newItems.add(item);
                    });
                }
            });
        }

        // 3. Bulk Insert
        if (!newItems.isEmpty()) {
            tripMapper.bulkInsertItineraryItems(newItems);
        }
    }

    @Transactional(readOnly = true)
    public com.triparchive.trip_archive.dto.PlaceReviewStatsResponseDto getPlaceReviews(String token, Long tripId,
            String placeId) {
        // 1. Validation
        if (!jwtTokenProvider.validateToken(token)) {
            throw new IllegalArgumentException("Invalid Token");
        }

        // 2. Step 1: Check Itinerary Item for Place Info
        Map<String, String> placeInfo = tripMapper.selectPlaceInfoInTrip(tripId, placeId);
        if (placeInfo == null) {
            // Requirement says throw 404
            throw new com.triparchive.trip_archive.exception.ReviewNotFoundException("해당 여행 일정에서 장소를 찾을 수 없습니다.");
            // Reuse ReviewNotFoundException or similar, implying 404
        }

        String placeName = placeInfo.get("placeName");
        String address = placeInfo.get("address");

        // 3. Step 2 & 3: Get Reviews and Stats for this placeName
        // Stats
        Map<String, Object> stats = reviewMapper.selectPlaceReviewStats(placeName);
        Double avgRating = 0.0;
        Integer ratingCount = 0;
        if (stats != null) {
            avgRating = stats.get("avgRating") != null ? ((Number) stats.get("avgRating")).doubleValue() : 0.0;
            ratingCount = stats.get("ratingCount") != null ? ((Number) stats.get("ratingCount")).intValue() : 0;
        }

        // Distribution
        List<Map<String, Object>> distList = reviewMapper.selectPlaceRatingDistribution(placeName);
        java.util.Map<Integer, Long> distribution = new java.util.HashMap<>();
        for (Map<String, Object> d : distList) {
            Integer r = ((Number) d.get("rating")).intValue();
            Long c = ((Number) d.get("count")).longValue();
            distribution.put(r, c);
        }

        // Review List
        com.triparchive.trip_archive.dto.ReviewSearchCondition condition = com.triparchive.trip_archive.dto.ReviewSearchCondition
                .builder()
                .tripId(tripId)
                .scope("place")
                .placeName(placeName)
                .offset(0)
                .limit(1000)
                .build();

        List<com.triparchive.trip_archive.dto.ReviewResponseDto> reviews = reviewMapper.selectReviews(condition);

        // Populate specific fields if needed
        reviews.forEach(r -> {
            r.setImages(reviewMapper.selectImagesByReviewId(r.getReviewId()));
        });

        return com.triparchive.trip_archive.dto.PlaceReviewStatsResponseDto.builder()
                .placeId(placeId)
                .placeName(placeName)
                .address(address)
                .avgRating(avgRating)
                .ratingCount(ratingCount)
                .ratingDistribution(distribution)
                .reviews(reviews)
                .build();
    }

    @Transactional
    public void toggleVisitStatus(String token, Long tripId, Long itemId) {
        if (!jwtTokenProvider.validateToken(token)) {
            throw new IllegalArgumentException("Invalid Token");
        }
        String username = jwtTokenProvider.getUsername(token); // Fix: use getUsername instead of getClaims

        // 1. Check Trip Member
        List<TripMemberDto> members = tripMapper.selectTripMembers(tripId);
        boolean isMember = members.stream().anyMatch(m -> m.getUsername().equals(username));
        if (!isMember) {
            throw new SecurityException("이 여행에 접근할 권한이 없습니다.");
        }

        // 2. Get current status
        Boolean isVisited = tripMapper.selectVisitStatus(itemId);
        if (isVisited == null) {
            throw new IllegalArgumentException("Item not found");
        }

        // 4. Toggle
        tripMapper.toggleVisitStatus(itemId);
    }
}
