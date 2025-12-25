package com.triparchive.trip_archive.dto;

import lombok.Builder;
import lombok.Data;
import java.util.List;
import java.util.Map;

@Data
@Builder
public class PlaceReviewStatsResponseDto {
    private String placeId;
    private String placeName;
    private String address;
    private Double avgRating;
    private Integer ratingCount;
    private Map<Integer, Long> ratingDistribution;
    private List<ReviewResponseDto> reviews;
}
