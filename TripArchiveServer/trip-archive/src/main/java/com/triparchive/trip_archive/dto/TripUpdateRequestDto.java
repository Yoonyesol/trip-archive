package com.triparchive.trip_archive.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class TripUpdateRequestDto {
    private String title;
    private String startDate;
    private String endDate;
    private String description;
}
