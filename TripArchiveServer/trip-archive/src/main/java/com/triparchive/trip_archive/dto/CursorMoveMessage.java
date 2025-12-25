package com.triparchive.trip_archive.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CursorMoveMessage {
    private Long tripId;
    private String username;
    private String nickname;
    private String color;
    private Double lat;
    private Double lng;
    private Boolean isMapOver;
}
