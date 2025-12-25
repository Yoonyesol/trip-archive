package com.triparchive.trip_archive.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class IntroUpdateDto {
    @Size(max=100)
    private String intro;
}
