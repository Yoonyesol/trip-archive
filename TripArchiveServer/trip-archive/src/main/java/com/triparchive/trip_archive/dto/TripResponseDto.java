package com.triparchive.trip_archive.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TripResponseDto {
    private Long tripId;
    private String title;
    private String creatorUsername;
    private LocalDate startDate;
    private LocalDate endDate;
    private String description;
    private int memberCount;
    private List<TripMemberDto> members;
    private String status;
    private String inviteCode;
    // Helper field for service layer logic if needed, or we can just rely on
    // members list being populated in service
    // But per plan, I will add members list.
}
