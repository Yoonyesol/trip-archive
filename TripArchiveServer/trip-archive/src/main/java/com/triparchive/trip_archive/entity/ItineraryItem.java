package com.triparchive.trip_archive.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ItineraryItem {
    private Long itemId;
    private Long tripId;
    private Integer dayNumber;
    private Integer orderIndex;
    private String placeName;
    private String placeId;
    private String address;
    private Double lat;
    private Double lng;
    private String category;
    private Boolean isVisited;
    private String username;
    private LocalDateTime createdAt;
}
