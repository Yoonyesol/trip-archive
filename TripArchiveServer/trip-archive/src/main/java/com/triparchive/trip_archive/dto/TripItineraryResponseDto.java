package com.triparchive.trip_archive.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.util.List;
import java.util.Map;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TripItineraryResponseDto {
    private Long tripId;
    private Map<Integer, List<ItineraryItemDto>> itinerary;
}
