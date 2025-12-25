package com.triparchive.trip_archive.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReviewDetailResponseDto {
    private Long reviewId;
    private String content;
    private String region;
    private String placeName;
    private Integer rating;
    private String author;
    private String authorUsername;
    private LocalDate startDate;
    private LocalDate endDate;
    private String visibility;
    private Long tripId;
    private List<String> images;

    // Additional fields for detail view
    private Boolean isPublic;
    private Boolean isLiked;
    private Boolean isMyReview;
    private LocalDateTime createdAt;

    private List<ReviewLikeDto> likes;
    private List<CommentDto> comments;
}
