package com.triparchive.trip_archive.dto;

import lombok.Data;

@Data
public class RecentRegionDto {
    private String province;
    private String city;
    private String color;
    private String colorName;
    private String coloredAt;
    private Long tripId;
}
