package com.triparchive.trip_archive.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;


@Data
public class NicknameUpdateDto {

    @NotBlank(message = "The 'nickname' field is required.")
    @Size(max = 20, message = "Nickname must be less than 20 characters.")
    private String nickname;


}
