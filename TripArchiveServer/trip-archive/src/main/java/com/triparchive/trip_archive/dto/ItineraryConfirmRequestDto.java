package com.triparchive.trip_archive.dto;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import java.util.List;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
public class ItineraryConfirmRequestDto {
    private Map<Integer, List<ItineraryItemDto>> itinerary;
}
