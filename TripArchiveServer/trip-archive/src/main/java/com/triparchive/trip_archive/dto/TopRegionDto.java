package com.triparchive.trip_archive.dto;

import lombok.Data;

@Data
public class TopRegionDto {
    private String province;
    private String city;
    private int visitCount;
    private int rank;
}
