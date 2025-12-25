package com.triparchive.trip_archive.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReviewUpdateRequestDto {
    private String region;
    private String placeName;
    private Integer rating;
    private String content;
    private LocalDate startDate;
    private LocalDate endDate;
    private String visibility;
    private Long tripId;
    private List<MultipartFile> images;
    private List<String> existingUrls;
}
