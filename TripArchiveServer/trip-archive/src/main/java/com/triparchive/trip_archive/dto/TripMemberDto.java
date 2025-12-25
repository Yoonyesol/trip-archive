package com.triparchive.trip_archive.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TripMemberDto {
    private String username;
    private String nickname;
    private String url;
    private String role;
    private String color;
    private LocalDateTime joinedAt;
}
