package com.triparchive.trip_archive.dto;

import lombok.Data;

@Data
public class MapRegionDto {
    private String province;
    private String city;
    private String color;
    private String colorName;

    @com.fasterxml.jackson.annotation.JsonProperty("tripId")
    private Long tripId;
}
