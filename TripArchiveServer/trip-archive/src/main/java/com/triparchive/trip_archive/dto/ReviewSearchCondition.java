package com.triparchive.trip_archive.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ReviewSearchCondition {
    private Long tripId;
    private String scope;
    private String province;
    private String city;
    private String sort;
    private String placeName;
    private String visibility;
    private String myUsername; // For isLiked, isMyReview checks
    private int offset;
    private int limit;
}
