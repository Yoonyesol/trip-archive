package com.triparchive.trip_archive.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class MapRegion {
    private Long mapId;
    private String username;
    private Long tripId;
    private String province;
    private String city;
    private String color;
    private String colorName;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
