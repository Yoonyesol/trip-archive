package com.triparchive.trip_archive.dto;

import lombok.Data;
import java.time.LocalDate;

@Data
public class TripSummaryDto {
    private Long tripId;
    private String title;
    private String description;
    private LocalDate startDate;
    private LocalDate endDate;
    private int memberCount;
    private int regionCount;
    private int reviewCount;
    private int placeCount;
}
