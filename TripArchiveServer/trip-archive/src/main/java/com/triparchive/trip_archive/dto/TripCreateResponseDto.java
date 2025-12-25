package com.triparchive.trip_archive.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TripCreateResponseDto {
    private Long tripId;
    private String title;
    private String inviteCode;
    private LocalDateTime createdAt;
}
