package com.triparchive.trip_archive.service;

import com.triparchive.trip_archive.dto.LoginDto;
import com.triparchive.trip_archive.mapper.UserMapper;
import com.triparchive.trip_archive.security.JwtTokenProvider;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class UserServiceTest {

    @Mock
    private UserMapper userMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @InjectMocks
    private UserService userService;

    @Test
    @DisplayName("Login Success")
    void login_success() {
        // given
        LoginDto request = new LoginDto();
        request.setUsername("testuser");
        request.setPassword("password");

        com.triparchive.trip_archive.entity.User user = new com.triparchive.trip_archive.entity.User();
        user.setId(1);
        user.setUsername("testuser");
        user.setPassword("encodedPassword");

        when(userMapper.findByUsername("testuser")).thenReturn(user);
        when(passwordEncoder.matches("password", "encodedPassword")).thenReturn(true);
        when(jwtTokenProvider.createAccessToken("testuser")).thenReturn("accessToken");
        when(jwtTokenProvider.createRefreshToken("testuser")).thenReturn("refreshToken");

        // when
        Map<String, String> result = userService.login(request);

        // then
        assertNotNull(result);
        assertEquals("accessToken", result.get("accessToken"));
        assertEquals("refreshToken", result.get("refreshToken"));
    }

    @Test
    @DisplayName("Login Failed - User Not Found")
    void login_failed_userNotFound() {
        // given
        LoginDto request = new LoginDto();
        request.setUsername("unknown");
        request.setPassword("password");

        when(userMapper.findByUsername("unknown")).thenReturn(null);

        // when & then
        assertThrows(IllegalArgumentException.class, () -> userService.login(request));
    }

    @Test
    @DisplayName("Login Failed - Invalid Password")
    void login_failed_invalidPassword() {
        // given
        LoginDto request = new LoginDto();
        request.setUsername("testuser");
        request.setPassword("wrongpassword");

        com.triparchive.trip_archive.entity.User user = new com.triparchive.trip_archive.entity.User();
        user.setId(1);
        user.setUsername("testuser");
        user.setPassword("encodedPassword");

        when(userMapper.findByUsername("testuser")).thenReturn(user);
        when(passwordEncoder.matches("wrongpassword", "encodedPassword")).thenReturn(false);

        // when & then
        assertThrows(IllegalArgumentException.class, () -> userService.login(request));
    }

    @Test
    @DisplayName("Reissue Success")
    void reissue_success() {
        // given
        String refreshToken = "validRefreshToken";
        com.triparchive.trip_archive.entity.User user = new com.triparchive.trip_archive.entity.User();
        user.setUsername("testuser");

        when(jwtTokenProvider.validateToken(refreshToken)).thenReturn(true);
        when(jwtTokenProvider.getUsername(refreshToken)).thenReturn("testuser");
        when(userMapper.findByUsername("testuser")).thenReturn(user);
        when(jwtTokenProvider.createAccessToken("testuser")).thenReturn("newAccessToken");
        when(jwtTokenProvider.createRefreshToken("testuser")).thenReturn("newRefreshToken");

        // when
        Map<String, String> result = userService.reissue(refreshToken);

        // then
        assertNotNull(result);
        assertEquals("newAccessToken", result.get("accessToken"));
        assertEquals("newRefreshToken", result.get("refreshToken"));
    }

    @Test
    @DisplayName("Reissue Failed - Invalid Token")
    void reissue_failed_invalidToken() {
        // given
        String refreshToken = "invalidRefreshToken";
        when(jwtTokenProvider.validateToken(refreshToken)).thenReturn(false);

        // when & then
        assertThrows(IllegalArgumentException.class, () -> userService.reissue(refreshToken));
    }

    @Test
    @DisplayName("Reissue Failed - User Not Found")
    void reissue_failed_userNotFound() {
        // given
        String refreshToken = "validRefreshToken";
        when(jwtTokenProvider.validateToken(refreshToken)).thenReturn(true);
        when(jwtTokenProvider.getUsername(refreshToken)).thenReturn("unknownUser");
        when(userMapper.findByUsername("unknownUser")).thenReturn(null);

        // when & then
        assertThrows(IllegalArgumentException.class, () -> userService.reissue(refreshToken));
    }

    @Test
    @DisplayName("Update Nickname Success")
    void updateNickname_success() {
        // given
        String token = "validToken";
        String username = "testuser";
        String newNickname = "newNick";

        com.triparchive.trip_archive.entity.User user = new com.triparchive.trip_archive.entity.User();
        user.setUsername(username);
        user.setNickname("oldNick");

        when(jwtTokenProvider.validateToken(token)).thenReturn(true);
        when(jwtTokenProvider.getUsername(token)).thenReturn(username);
        when(userMapper.findByUsername(username)).thenReturn(user);
        when(jwtTokenProvider.createAccessToken(username)).thenReturn("newAccessToken");
        when(jwtTokenProvider.createRefreshToken(username)).thenReturn("newRefreshToken");

        // when
        Map<String, String> result = userService.updateNickname(token, newNickname);

        // then
        assertNotNull(result);
        assertEquals("newAccessToken", result.get("accessToken"));
        assertEquals("newRefreshToken", result.get("refreshToken"));
    }

    @Test
    @DisplayName("Update Nickname Failed - Invalid Token")
    void updateNickname_failed_invalidToken() {
        // given
        String token = "invalidToken";
        String newNickname = "newNick";

        when(jwtTokenProvider.validateToken(token)).thenReturn(false);

        // when & then
        assertThrows(IllegalArgumentException.class, () -> userService.updateNickname(token, newNickname));
    }

    @Test
    @DisplayName("Update Nickname Failed - User Not Found")
    void updateNickname_failed_userNotFound() {
        // given
        String token = "validToken";
        String username = "unknownUser";
        String newNickname = "newNick";

        when(jwtTokenProvider.validateToken(token)).thenReturn(true);
        when(jwtTokenProvider.getUsername(token)).thenReturn(username);
        when(userMapper.findByUsername(username)).thenReturn(null);

        // when & then
        assertThrows(IllegalArgumentException.class, () -> userService.updateNickname(token, newNickname));
    }
}
