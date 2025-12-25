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
public class TripDetailResponseDto {
    private Long tripId;
    private String title;
    private String description;
    private LocalDate startDate;
    private LocalDate endDate;
    private int tripDuration;
    private String inviteCode;
    private LocalDateTime createdAt;
    private List<TripMemberDto> members;
}
