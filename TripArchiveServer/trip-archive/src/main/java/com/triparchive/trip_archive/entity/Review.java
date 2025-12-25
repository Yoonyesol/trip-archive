package com.triparchive.trip_archive.entity;

import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class Review {
    private Long reviewId;
    private String username;
    private Long tripId;
    private String placeName;
    private Integer rating;
    private String title;
    private String content;
    private String province;
    private String city;
    private LocalDate startDate;
    private LocalDate endDate;
    private String visibility;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
