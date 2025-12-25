package com.triparchive.trip_archive.service;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class VerificationService {

    private final EmailService emailService;


    // 동시성 처리를 위해 ConcurrentHashMap 사용
    private final Map<String, String> verificationStore = new ConcurrentHashMap<>();

    // 1. 인증코드 생성 및 메일 발송
    public void sendVerificationCode(String username) {
        String code = createCode();

        // 저장소에 저장 (이미 있으면 덮어쓰기)
        verificationStore.put(username, code);

        // 메일 발송
        emailService.sendEmail(username, code);
    }

    // 2. 인증코드 확인
    public boolean verifyCode(String username, String inputCode) {
        // 이메일이 존재하는지 확인
        if (!verificationStore.containsKey(username)) {
            return false;
        }

        String storedCode = verificationStore.get(username);

        // 코드가 일치하는지 확인
        boolean isMatch = storedCode.equals(inputCode);

        if (isMatch) {
            // 인증 성공 시, 재사용 방지를 위해 삭제 (선택 사항)
            verificationStore.remove(username);
        }

        return isMatch;
    }

    // 6자리 랜덤 숫자 생성
    private String createCode() {
        Random random = new Random();
        int code = 100000 + random.nextInt(900000);
        return String.valueOf(code);
    }
}