package com.campus.event.service;

import com.campus.event.entity.User;
import com.campus.event.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class OtpService {

    private static final Logger logger = LoggerFactory.getLogger(OtpService.class);
    private static final int OTP_LENGTH = 6;
    private static final int OTP_EXPIRY_MINUTES = 5;
    private final SecureRandom random = new SecureRandom();

    @Autowired
    private UserRepository userRepository;

    /**
     * Generate a 6-digit OTP and store it on the user entity with a 5-minute expiry.
     */
    public String generateAndStoreOtp(User user) {
        String otp = generateOtp();
        user.setOtp(otp);
        user.setOtpExpiry(LocalDateTime.now().plusMinutes(OTP_EXPIRY_MINUTES));
        userRepository.save(user);
        logger.info("OTP generated for user: {}", user.getEmail());
        
        System.out.println("\n==========================================");
        System.out.println("🔔 DEV MODE: Generated OTP for " + user.getEmail() + " is: " + otp);
        System.out.println("==========================================\n");
        
        return otp;
    }

    /**
     * Validate the OTP for a given email.
     * Returns true if OTP matches and is not expired.
     */
    public boolean validateOtp(String email, String otp) {
        Optional<User> userOpt = userRepository.findByEmail(email);
        if (userOpt.isEmpty()) {
            logger.warn("OTP validation failed: user not found for email: {}", email);
            return false;
        }

        User user = userOpt.get();

        if (user.getOtp() == null || user.getOtpExpiry() == null) {
            logger.warn("OTP validation failed: no OTP set for user: {}", email);
            return false;
        }

        if (LocalDateTime.now().isAfter(user.getOtpExpiry())) {
            logger.warn("OTP validation failed: OTP expired for user: {}", email);
            return false;
        }

        if (!user.getOtp().equals(otp)) {
            logger.warn("OTP validation failed: incorrect OTP for user: {}", email);
            return false;
        }

        logger.info("OTP validated successfully for user: {}", email);
        return true;
    }

    /**
     * Clear OTP fields after successful verification.
     */
    public void clearOtp(User user) {
        user.setOtp(null);
        user.setOtpExpiry(null);
        userRepository.save(user);
    }

    /**
     * Store a UUID reset token in the OTP field after successful OTP verification.
     * This token is used to authorize the password reset page.
     */
    public void storeResetToken(User user, String resetToken) {
        user.setOtp(resetToken);
        user.setOtpExpiry(LocalDateTime.now().plusMinutes(10)); // 10 min to complete reset
        userRepository.save(user);
        logger.info("Reset token stored for user: {}", user.getEmail());
    }

    /**
     * Generate a random 6-digit numeric OTP.
     */
    private String generateOtp() {
        int otpValue = 100000 + random.nextInt(900000);
        return String.valueOf(otpValue);
    }
}

