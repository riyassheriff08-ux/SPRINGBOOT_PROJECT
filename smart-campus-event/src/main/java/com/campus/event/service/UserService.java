package com.campus.event.service;

import com.campus.event.dto.UserRegistrationDto;
import com.campus.event.entity.User;
import com.campus.event.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    public User registerUser(UserRegistrationDto dto) {
        if (userRepository.existsByEmail(dto.getEmail())) {
            throw new RuntimeException("Email already registered: " + dto.getEmail());
        }

        User user = new User();
        user.setFullName(dto.getFullName());
        user.setEmail(dto.getEmail());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setDepartment(dto.getDepartment());
        user.setRole(User.Role.STUDENT);
        user.setBadge("Newcomer");
        user.setEnabled(false); // Account disabled until OTP verification

        return userRepository.save(user);
    }

    /**
     * Activate a user account after successful OTP verification.
     */
    public void activateUser(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found with email: " + email));
        user.setEnabled(true);
        user.setOtp(null);
        user.setOtpExpiry(null);
        userRepository.save(user);
    }

    public Optional<User> findByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    public User findById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + id));
    }

    public void updateBadge(User user) {
        int attended = user.getEventsAttended();
        if (attended >= 20) {
            user.setBadge("🏆 Legend");
        } else if (attended >= 15) {
            user.setBadge("💎 Diamond");
        } else if (attended >= 10) {
            user.setBadge("🥇 Gold");
        } else if (attended >= 5) {
            user.setBadge("🥈 Silver");
        } else if (attended >= 2) {
            user.setBadge("🥉 Bronze");
        } else {
            user.setBadge("🌟 Newcomer");
        }
        userRepository.save(user);
    }

    public long countUsers() {
        return userRepository.count();
    }

    /**
     * Update user password and clear OTP fields (used for password reset).
     */
    public void updatePassword(String email, String newPassword) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found with email: " + email));
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setOtp(null);
        user.setOtpExpiry(null);
        userRepository.save(user);
    }

    /**
     * Verify raw password against the hashed password in the database.
     */
    public boolean validateCredentials(String email, String rawPassword) {
        Optional<User> userOpt = userRepository.findByEmail(email);
        if (userOpt.isPresent()) {
            return passwordEncoder.matches(rawPassword, userOpt.get().getPassword());
        }
        return false;
    }
}



