package com.triparchive.trip_archive.service;

import com.triparchive.trip_archive.dto.LoginDto;
import com.triparchive.trip_archive.dto.PasswordUpdateDto;
import com.triparchive.trip_archive.dto.SignupDto;
import com.triparchive.trip_archive.entity.User;
import com.triparchive.trip_archive.mapper.UserMapper;
import com.triparchive.trip_archive.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserMapper userMapper;
    private final JwtTokenProvider jwtTokenProvider;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public void signup(SignupDto signupDto) {
        if (userMapper.findByUsername(signupDto.getUsername()) != null) {
            throw new IllegalArgumentException("Email already exists");
        }
        if (userMapper.findByNickname(signupDto.getNickname()) != null) {
            throw new IllegalArgumentException("Nickname already exists");
        }

        User user = new User();
        user.setUsername(signupDto.getUsername());
        user.setPassword(passwordEncoder.encode(signupDto.getPassword()));
        user.setNickname(signupDto.getNickname());

        userMapper.save(user);
    }

    public Map<String, String> login(LoginDto loginRequest) {
        com.triparchive.trip_archive.entity.User user = userMapper.findByUsername(loginRequest.getUsername());

        if (user == null) {
            throw new IllegalArgumentException("User not found");
        }
        if (!passwordEncoder.matches(loginRequest.getPassword(), user.getPassword())) {
            throw new IllegalArgumentException("Invalid password");
        }

        String accessToken = jwtTokenProvider.createAccessToken(user.getUsername());
        String refreshToken = jwtTokenProvider.createRefreshToken(user.getUsername());

        Map<String, String> tokens = new HashMap<>();
        tokens.put("accessToken", accessToken);
        tokens.put("refreshToken", refreshToken);

        return tokens;
    }

    public void logout(String accessToken, String refreshToken) {
        jwtTokenProvider.invalidateToken(accessToken);
        jwtTokenProvider.invalidateToken(refreshToken);
    }

    public Map<String, String> reissue(String refreshToken) {
        if (!jwtTokenProvider.validateToken(refreshToken)) {
            throw new IllegalArgumentException("Invalid Refresh Token");
        }

        String username = jwtTokenProvider.getUsername(refreshToken);
        com.triparchive.trip_archive.entity.User user = userMapper.findByUsername(username);

        if (user == null) {
            throw new IllegalArgumentException("User not found");
        }

        String newAccessToken = jwtTokenProvider.createAccessToken(user.getUsername());
        String newRefreshToken = jwtTokenProvider.createRefreshToken(user.getUsername());

        // Rotate Refresh Token: Invalidate the old one
        jwtTokenProvider.invalidateToken(refreshToken);

        Map<String, String> tokens = new HashMap<>();
        tokens.put("accessToken", newAccessToken);
        tokens.put("refreshToken", newRefreshToken);

        return tokens;
    }

    public Map<String, String> updateNickname(String token, String nickname) {
        if (!jwtTokenProvider.validateToken(token)) {
            throw new IllegalArgumentException("Invalid Token");
        }

        String username = jwtTokenProvider.getUsername(token);
        com.triparchive.trip_archive.entity.User user = userMapper.findByUsername(username);

        if (user == null) {
            throw new IllegalArgumentException("User not found");
        }

        if (userMapper.findByNickname(nickname) != null) {
            throw new IllegalArgumentException("Nickname already exists");
        }

        userMapper.updateNickname(username, nickname);

        // Re-issue tokens
        String newAccessToken = jwtTokenProvider.createAccessToken(username);
        String newRefreshToken = jwtTokenProvider.createRefreshToken(username); // Optional: Rotate refresh token

        Map<String, String> tokens = new HashMap<>();
        tokens.put("accessToken", newAccessToken);
        tokens.put("refreshToken", newRefreshToken);

        return tokens;
    }
    public Map<String,String>updateIntro(String token,String intro){
        if (!jwtTokenProvider.validateToken(token)) {
            throw new IllegalArgumentException("Invalid Token");
        }

        String username = jwtTokenProvider.getUsername(token);
        com.triparchive.trip_archive.entity.User user = userMapper.findByUsername(username);

        if (user == null) {
            throw new IllegalArgumentException("User not found");
        }


        userMapper.updateIntro(username,intro);
        // Re-issue tokens
        String newAccessToken = jwtTokenProvider.createAccessToken(username);
        String newRefreshToken = jwtTokenProvider.createRefreshToken(username); // Optional: Rotate refresh token

        Map<String, String> tokens = new HashMap<>();
        tokens.put("accessToken", newAccessToken);
        tokens.put("refreshToken", newRefreshToken);

        return tokens;
    }
    public void updatePassword(String token, PasswordUpdateDto dto) {
            // 1. 토큰 검증
             if (!jwtTokenProvider.validateToken(token)) {
                    throw new IllegalArgumentException("Invalid Token");
                }
           // 2. 사용자 조회
           String username = jwtTokenProvider.getUsername(token);
            com.triparchive.trip_archive.entity.User user = userMapper.findByUsername(username);

            if (user == null) {
                     throw new IllegalArgumentException("User not found");
                 }

            // 3. 현재 비밀번호 확인
            if (!passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
                    throw new IllegalArgumentException("Current password incorrect");
            }

            // 4. 새 비밀번호 암호화 및 업데이트
             String encodedNewPassword = passwordEncoder.encode(dto.getNewPassword());
             userMapper.updatePassword(username, encodedNewPassword);
         }

    public Map<String, String> updateProfileImage(String token, String url) {
        if (!jwtTokenProvider.validateToken(token)) {
            throw new IllegalArgumentException("Invalid Token");
        }

        String username = jwtTokenProvider.getUsername(token);
        com.triparchive.trip_archive.entity.User user = userMapper.findByUsername(username);

        if (user == null) {
            throw new IllegalArgumentException("User not found");
        }

        userMapper.updateProfileImage(username, url);

        // Re-issue tokens
        String newAccessToken = jwtTokenProvider.createAccessToken(username);
        String newRefreshToken = jwtTokenProvider.createRefreshToken(username);

        Map<String, String> tokens = new HashMap<>();
        tokens.put("accessToken", newAccessToken);
        tokens.put("refreshToken", newRefreshToken);

        return tokens;
    }
    public User getUserInfo(String token){
        if (!jwtTokenProvider.validateToken(token)) {
            throw new IllegalArgumentException("Invalid Token");
        }
        String username= jwtTokenProvider.getUsername(token);
        User user=userMapper.findByUsername(username);
        if(user==null){
            throw new IllegalArgumentException("User not found");
        }
        return user;
    }
}
