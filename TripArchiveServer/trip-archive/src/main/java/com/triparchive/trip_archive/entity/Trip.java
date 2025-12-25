package com.triparchive.trip_archive.entity;

import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class Trip {
    private Long tripId;
    private String username;
    private String title;
    private LocalDate startDate;
    private LocalDate endDate;
    private String description;
    private String inviteCode;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
