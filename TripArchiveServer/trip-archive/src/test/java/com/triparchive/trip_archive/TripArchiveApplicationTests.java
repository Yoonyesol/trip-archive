package com.triparchive.trip_archive;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@SpringBootTest
class TripArchiveApplicationTests {

    @Test
    void contextLoads() {
    }

    @Test
    void generate_password_for_test() {
        BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        String rawPassword = "MyPass@123"; // 여기에 암호화할 비밀번호를 입력하세요.
        String encodedPassword = passwordEncoder.encode(rawPassword);
        System.out.println("암호화된 비밀번호: " + encodedPassword);
    }
}
