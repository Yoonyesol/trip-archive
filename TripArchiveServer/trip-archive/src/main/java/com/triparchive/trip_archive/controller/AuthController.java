package com.triparchive.trip_archive.controller;

import com.triparchive.trip_archive.dto.LoginDto;

import com.triparchive.trip_archive.service.UserService;
import com.triparchive.trip_archive.service.VerificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final VerificationService verificationService;
    private final UserService userService;

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginDto user) {
        Map<String, String> tokens = userService.login(user);
        String accessToken = tokens.get("accessToken");
        String refreshToken = tokens.get("refreshToken");

        ResponseCookie cookie = ResponseCookie.from("refreshToken", refreshToken)
                .httpOnly(true)
                // .secure(true) // Set to true in production
                .path("/")
                .maxAge(7 * 24 * 60 * 60)
                .sameSite("Strict")
                .build();

        return ResponseEntity.noContent()
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .build();
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(@RequestHeader(HttpHeaders.AUTHORIZATION) String token,
            @CookieValue(value = "refreshToken", required = false) String refreshToken) {
        String accessToken = token.substring(7);
        userService.logout(accessToken, refreshToken);

        ResponseCookie cookie = ResponseCookie.from("refreshToken", "")
                .httpOnly(true)
                .path("/")
                .maxAge(0)
                .sameSite("Strict")
                .build();

        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .build();
    }

    @PostMapping("/reissue")
    public ResponseEntity<?> reissue(@CookieValue(value = "refreshToken", required = false) String refreshToken) {
        if (refreshToken == null) {
            return ResponseEntity.badRequest().build();
        }

        try {
            Map<String, String> tokens = userService.reissue(refreshToken);
            String newAccessToken = tokens.get("accessToken");
            String newRefreshToken = tokens.get("refreshToken");

            ResponseCookie cookie = ResponseCookie.from("refreshToken", newRefreshToken)
                    .httpOnly(true)
                    // .secure(true)
                    .path("/")
                    .maxAge(7 * 24 * 60 * 60)
                    .sameSite("Strict")
                    .build();

            return ResponseEntity.noContent()
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + newAccessToken)
                    .header(HttpHeaders.SET_COOKIE, cookie.toString())
                    .build();
        } catch (IllegalArgumentException e) {
            ResponseCookie cookie = ResponseCookie.from("refreshToken", "")
                    .httpOnly(true)
                    .path("/")
                    .maxAge(0)
                    .sameSite("Strict")
                    .build();
            return ResponseEntity.status(401)
                    .header(HttpHeaders.SET_COOKIE, cookie.toString())
                    .build();
        }
    }
    // 인증코드 전송 요청
    @PostMapping("/send-code")
    public ResponseEntity<String> sendCode(@RequestParam String username) {
        verificationService.sendVerificationCode(username);
        return ResponseEntity.ok("인증 코드가 발송되었습니다.");
    }

    // 인증코드 확인 요청
    @PostMapping("/verify-code")
    public ResponseEntity<String> verifyCode(@RequestParam String username,
                                             @RequestParam String code) {
        boolean result = verificationService.verifyCode(username, code);

        if (result) {
            return ResponseEntity.ok("인증 성공!");
        } else {
            return ResponseEntity.status(400).body("인증 실패: 코드가 일치하지 않거나 만료되었습니다.");
        }
    }

}
