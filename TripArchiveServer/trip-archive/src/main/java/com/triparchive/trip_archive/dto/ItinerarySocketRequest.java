package com.triparchive.trip_archive.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
@NoArgsConstructor
public class ItinerarySocketRequest {
    private Long tripId;
    private String username;
    private String nickname;
    private String action; // "ADD" or "DELETE"
    private Integer day;
    private Object data;
    private String lastModifiedAt;
    private String message;

    @Getter
    @Setter
    @ToString
    public static class ItineraryItemData {
        private String placeId;

        @JsonProperty("place_name")
        private String placeName;

        private String address;
        private Double lat;
        private Double lng;
        private String category;
        private Integer order;

        private String addedAt;

        private AddedBy addedBy;
    }

    @Getter
    @Setter
    @ToString
    public static class AddedBy {
        private String username;
        private String nickname;
    }
}
