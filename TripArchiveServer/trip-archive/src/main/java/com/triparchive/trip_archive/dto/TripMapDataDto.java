package com.triparchive.trip_archive.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TripMapDataDto {
    private Long tripId;
    private List<MapRegionDto> regions;
    private MapStatisticsDto statistics;
}
