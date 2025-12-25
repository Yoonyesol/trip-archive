package com.triparchive.trip_archive.controller;

import com.triparchive.trip_archive.dto.IntroUpdateDto;
import com.triparchive.trip_archive.dto.NicknameUpdateDto;
import com.triparchive.trip_archive.dto.PasswordUpdateDto;
import com.triparchive.trip_archive.dto.SignupDto;
import com.triparchive.trip_archive.entity.User;
import com.triparchive.trip_archive.service.FirebaseStorageService;
import com.triparchive.trip_archive.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {
    private final FirebaseStorageService firebaseStorageService;
    private final UserService userService;

    @PostMapping("/signup")
    public ResponseEntity<Void> signup(@Valid @RequestBody SignupDto signupDto) {
        userService.signup(signupDto);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PatchMapping("/intro")
    public ResponseEntity<?>updateIntro( @RequestHeader(HttpHeaders.AUTHORIZATION) String token,
                                         @Valid @RequestBody IntroUpdateDto introUpdateDto) {
        if (token == null || !token.startsWith("Bearer ")) {
            return ResponseEntity.status(401).build();
        }

        String accessToken = token.substring(7);

        try {
            Map<String, String> tokens = userService.updateIntro(accessToken, introUpdateDto.getIntro());
            String newAccessToken = tokens.get("accessToken");

            return ResponseEntity.noContent()
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + newAccessToken)
                    .build();

        } catch (IllegalArgumentException e) {
            if (e.getMessage().equals("Invalid Token") || e.getMessage().equals("User not found")) {
                return ResponseEntity.status(401).build();
            }
            throw e;
        }

    }
    @PatchMapping("/nickname")
    public ResponseEntity<?> updateNickname(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String token,
            @Valid @RequestBody NicknameUpdateDto nicknameUpdateDto) {

        if (token == null || !token.startsWith("Bearer ")) {
            return ResponseEntity.status(401).build();
        }

        String accessToken = token.substring(7);

        try {
            Map<String, String> tokens = userService.updateNickname(accessToken, nicknameUpdateDto.getNickname());
            String newAccessToken = tokens.get("accessToken");

            return ResponseEntity.noContent()
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + newAccessToken)
                    .build();

        } catch (IllegalArgumentException e) {
            // If token is invalid or user not found, return 401 per requirement context?
            // The spec says 401 is possible. UserService throws IllegalArgumentException for invalid token.
            // Global handler maps IllegalArgumentException to 400.
            // To be safe and follow spec for 401 on unauthorized, we catch here.
            if (e.getMessage().equals("Invalid Token") || e.getMessage().equals("User not found")) {
                return ResponseEntity.status(401).build();
            }
            throw e; // Let global handler handle validation errors or other bad requests
        }
    }
    @PatchMapping("/password")
    public ResponseEntity<String> updatePassword(@RequestHeader(HttpHeaders.AUTHORIZATION) String token,
                                                 @RequestBody PasswordUpdateDto dto) {

            // "Bearer " 접두사 제거 (토큰 처리 로직에 따라 다를 수 있음, 현재 프로젝트 로직 확인 필요)
            String actualToken = token.startsWith("Bearer ") ? token.substring(7) : token;

             userService.updatePassword(actualToken, dto);
            return ResponseEntity.ok("Password updated successfully");
    }
    @PostMapping("/profile")
    public ResponseEntity<?> uploadProfileImage(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String token,
            @RequestParam("file") MultipartFile file) {

        if (token == null || !token.startsWith("Bearer ")) {
            return ResponseEntity.status(401).build();
        }
        String accessToken = token.substring(7);

        try {
            if (file.isEmpty()) {
                return ResponseEntity.badRequest().body("파일이 비어있습니다.");
            }

            // 1. 파이어베이스에 업로드하고 URL 받아오기
            String imageUrl = firebaseStorageService.uploadFile(file);

            // 2. DB 업데이트 및 토큰 재발급
            Map<String, String> tokens = userService.updateProfileImage(accessToken, imageUrl);
            String newAccessToken = tokens.get("accessToken");

            return ResponseEntity.ok()
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + newAccessToken)
                    .body(imageUrl);

        } catch (IllegalArgumentException e) {
            if (e.getMessage().equals("Invalid Token") || e.getMessage().equals("User not found")) {
                return ResponseEntity.status(401).build();
            }
            throw e;
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().body("업로드 실패");
        }
    }

    @GetMapping("/profile")
    public ResponseEntity<?> getProfileImage(@RequestHeader(HttpHeaders.AUTHORIZATION) String token) {
        if (token == null || !token.startsWith("Bearer ")) {
            return ResponseEntity.status(401).build();
        }
        String accessToken = token.substring(7);

        try {
            User user = userService.getUserInfo(accessToken);
            return ResponseEntity.ok(user.getUrl());
        } catch (IllegalArgumentException e) {
            if (e.getMessage().equals("Invalid Token") || e.getMessage().equals("User not found")) {
                return ResponseEntity.status(401).build();
            }
            throw e;
        }
    }

    @DeleteMapping("/profile")
    public ResponseEntity<?> deleteProfileImage(@RequestHeader(HttpHeaders.AUTHORIZATION) String token) {
        if (token == null || !token.startsWith("Bearer ")) {
            return ResponseEntity.status(401).build();
        }
        String accessToken = token.substring(7);

        try {
            User user = userService.getUserInfo(accessToken);

            if (user.getUrl() != null) {
                firebaseStorageService.deleteFile(user.getUrl());
            }

            // DB 업데이트 (url=null) 및 토큰 재발급
            Map<String, String> tokens = userService.updateProfileImage(accessToken, null);
            String newAccessToken = tokens.get("accessToken");

            return ResponseEntity.ok()
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + newAccessToken)
                    .body("프로필 사진이 삭제되었습니다.");

        } catch (IllegalArgumentException e) {
            if (e.getMessage().equals("Invalid Token") || e.getMessage().equals("User not found")) {
                return ResponseEntity.status(401).build();
            }
            throw e;
        }
    }
    @GetMapping("/userinfo")
     public ResponseEntity<?> getMyInfo(@RequestHeader(HttpHeaders.AUTHORIZATION) String token) {
             // 헤더 검증
             if (token == null || !token.startsWith("Bearer ")) {
                     return ResponseEntity.status(401).build();
                 }

             // "Bearer " 제거
             String accessToken = token.substring(7);

             try {
                     // 서비스 호출
                     User user = userService.getUserInfo(accessToken);

                     // 보안상 비밀번호는 null로 처리하거나, 별도의 DTO를 만들어 반환하는 것을 권장합니다.
                     user.setPassword(null);

                     return ResponseEntity.ok(user);
                 } catch (IllegalArgumentException e) {         // 토큰이 유효하지 않거나 유저가 없는 경우 401 반환
                     return ResponseEntity.status(401).build();
                 }
         }
}
