package com.clientsphere.backend.service;

import com.clientsphere.backend.entity.User;
import com.clientsphere.backend.entity.EmailVerificationOtp;

import com.clientsphere.backend.repository.UserRepository;
import com.clientsphere.backend.repository.EmailVerificationOtpRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Locale;

@Service
public class EmailVerificationService {

    private final UserRepository userRepository;

    private final EmailVerificationOtpRepository otpRepository;

    private final PasswordEncoder passwordEncoder;

    private final SecureRandom secureRandom =
            new SecureRandom();

    private static final int OTP_EXPIRY_MINUTES = 5;

    private static final int MAX_ATTEMPTS = 5;

    private static final int RESEND_COOLDOWN_SECONDS = 60;

    public EmailVerificationService(
            UserRepository userRepository,
            EmailVerificationOtpRepository otpRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.otpRepository = otpRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // Generate a secure six-digit OTP

    private String generateOtp() {

        return String.format(
                Locale.ROOT,
                "%06d",
                secureRandom.nextInt(1000000)
        );
    }

    // Generate and store OTP

    @Transactional
    public String createOtp(Long userId) {

        User user = userRepository
                .findByIdForUpdate(userId)
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Account not found"
                    )
                );

        if (user.isEmailVerified()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email is already verified"
            );
        }

        LocalDateTime now = LocalDateTime.now();

        EmailVerificationOtp record = otpRepository
                .findByUserIdForUpdate(userId)
                .orElse(null);

        // Prevent frequent OTP requests

        if (record != null
                && now.isBefore(
                    record.getCreatedAt()
                          .plusSeconds(
                              RESEND_COOLDOWN_SECONDS
                          ))) {

            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Please wait 60 seconds before requesting another OTP"
            );
        }

        String otp = generateOtp();

        if (record == null) {

            record = new EmailVerificationOtp();

            record.setUserId(userId);
        }

        record.setOtpHash(
                passwordEncoder.encode(otp)
        );

        record.setCreatedAt(now);

        record.setExpiresAt(
                now.plusMinutes(OTP_EXPIRY_MINUTES)
        );

        record.setAttempts(0);
        record.setUsed(false);
        record.setVerifiedAt(null);

        otpRepository.saveAndFlush(record);

        // Internal use by email delivery service only

        return otp;
    }

    // Verify the OTP

    @Transactional
    public boolean verifyOtp(
            Long userId,
            String enteredOtp) {

        User user = userRepository
                .findByIdForUpdate(userId)
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Account not found"
                    )
                );

        if (user.isEmailVerified()) {
            return false;
        }

        EmailVerificationOtp record = otpRepository
                .findByUserIdForUpdate(userId)
                .orElse(null);

        if (record == null || record.isUsed()) {
            return false;
        }

        LocalDateTime now = LocalDateTime.now();

        // Check expiration

        if (!now.isBefore(record.getExpiresAt())) {
            return false;
        }

        // Check maximum attempts

        if (record.getAttempts() >= MAX_ATTEMPTS) {
            return false;
        }

        // Validate OTP format and hash

        boolean validOtp =
                enteredOtp != null
                && enteredOtp.matches("[0-9]{6}")
                && passwordEncoder.matches(
                    enteredOtp,
                    record.getOtpHash()
                );

        if (!validOtp) {

            record.setAttempts(
                    record.getAttempts() + 1
            );

            otpRepository.save(record);

            return false;
        }

        // Mark OTP as used

        record.setUsed(true);
        record.setVerifiedAt(now);

        otpRepository.save(record);

        // Mark user email as verified

        user.setEmailVerified(true);
        user.setEmailVerifiedAt(now);

        userRepository.save(user);

        return true;
    }
}