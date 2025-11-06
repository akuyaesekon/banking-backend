package com.bankingsystem.util;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Component
@Slf4j
public class PhoneVerificationUtil {

    private final SecureRandom random;

    public PhoneVerificationUtil() {
        this.random = new SecureRandom();
    }

    public String generateVerificationCode() {
        int code = 100000 + random.nextInt(900000); // 6-digit code
        return String.valueOf(code);
    }

    public boolean isValidVerificationCode(String code) {
        return code != null &&
                code.length() == Constants.PHONE_VERIFICATION_CODE_LENGTH &&
                code.matches("\\d+");
    }

    public boolean isVerificationCodeExpired(java.time.LocalDateTime expiryTime) {
        return expiryTime == null || expiryTime.isBefore(java.time.LocalDateTime.now());
    }

    public java.time.LocalDateTime generateExpiryTime() {
        return java.time.LocalDateTime.now().plusMinutes(Constants.PHONE_VERIFICATION_EXPIRY_MINUTES);
    }
}