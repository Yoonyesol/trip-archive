package com.triparchive.trip_archive.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class LoginDto {

    @NotBlank(message = "The 'username' field is required.")
    @Size(max = 128, message = "Username must be less than 128 characters.")
    private String username;

    @NotBlank(message = "The 'password' field is required.")
    @Size(min = 8, max = 16, message = "Password must be between 8 and 16 characters.")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d)(?=.*[\\W_])[A-Za-z\\d\\W_]{8,16}$", message = "Password must contain at least one letter, one number, and one special character.")
    private String password;
}
