package com.triparchive.trip_archive.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ItineraryItemDto {
    private Long id;
    private String placeId;
    private String place_name; // Keeping naming convention from prompt
    private String address;
    private Double lat;
    private Double lng;
    private String category;
    private Integer order;
    private Boolean isVisited;
    private Double avgRating;
    private Integer ratingCount;
    private LocalDateTime addedAt;
    private AddedByDto addedBy;
    private Integer dayNumber; // For internal grouping

    @Getter
    @Setter
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class AddedByDto {
        private String username;
        private String nickname;
    }
}
