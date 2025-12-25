package com.triparchive.trip_archive.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReviewLikeResponseDto {
    private Long reviewId;
    private Boolean isLiked;
    private Integer likesCount;
}
