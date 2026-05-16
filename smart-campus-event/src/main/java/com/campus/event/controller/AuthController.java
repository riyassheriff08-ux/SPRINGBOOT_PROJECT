package com.campus.event.controller;

import com.campus.event.dto.UserRegistrationDto;
import com.campus.event.entity.User;
import com.campus.event.service.EmailService;
import com.campus.event.service.OtpService;
import com.campus.event.service.UserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import com.campus.event.service.CustomUserDetailsService;

import java.util.UUID;

@Controller
public class AuthController {

    @Autowired
    private UserService userService;

    @Autowired
    private OtpService otpService;

    @Autowired
    private EmailService emailService;

    @Autowired
    private CustomUserDetailsService userDetailsService;

    @GetMapping("/")
    public String home() {
        return "redirect:/login";
    }

    @GetMapping("/login")
    public String loginPage(@RequestParam(value = "error", required = false) String error,
                            @RequestParam(value = "logout", required = false) String logout,
                            @RequestParam(value = "verified", required = false) String verified,
                            @RequestParam(value = "disabled", required = false) String disabled,
                            @RequestParam(value = "passwordReset", required = false) String passwordReset,
                            Model model) {
        if (error != null) {
            model.addAttribute("error", "Invalid email or password. Please try again.");
        }
        if (logout != null) {
            model.addAttribute("success", "You have been logged out successfully.");
        }
        if (verified != null) {
            model.addAttribute("success", "Email verified successfully! You can now log in.");
        }
        if (disabled != null) {
            model.addAttribute("error", "Your account is not verified. Please check your email for the OTP.");
        }
        if (passwordReset != null) {
            model.addAttribute("success", "Password reset successfully! You can now log in with your new password.");
        }
        return "login";
    }

    @GetMapping("/register")
    public String registerPage(Model model) {
        model.addAttribute("user", new UserRegistrationDto());
        return "register";
    }

    @PostMapping("/register")
    public String registerUser(@Valid @ModelAttribute("user") UserRegistrationDto dto,
                               BindingResult result,
                               Model model,
                               RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            return "register";
        }

        if (!dto.getPassword().equals(dto.getConfirmPassword())) {
            model.addAttribute("error", "Passwords do not match!");
            return "register";
        }

        try {
            User user = userService.registerUser(dto);

            // Generate OTP and send email
            String otp = otpService.generateAndStoreOtp(user);
            emailService.sendOtpEmail(user.getEmail(), otp, user.getFullName());

            redirectAttributes.addFlashAttribute("info", "A 6-digit OTP has been sent to your email.");
            return "redirect:/verify-otp?email=" + user.getEmail();
        } catch (RuntimeException e) {
            model.addAttribute("error", e.getMessage());
            return "register";
        }
    }

    @GetMapping("/verify-otp")
    public String verifyOtpPage(@RequestParam("email") String email, Model model) {
        model.addAttribute("email", email);
        return "verify-otp";
    }

    @PostMapping("/verify-otp")
    public String verifyOtp(@RequestParam("email") String email,
                            @RequestParam("otp") String otp,
                            HttpServletRequest request,
                            jakarta.servlet.http.HttpServletResponse response,
                            Model model,
                            RedirectAttributes redirectAttributes) {
        if (otpService.validateOtp(email, otp)) {
            userService.activateUser(email);
            
            // Auto-login the user after successful verification (Spring Security 6 compliant)
            UserDetails userDetails = userDetailsService.loadUserByUsername(email);
            Authentication auth = new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
            
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(auth);
            SecurityContextHolder.setContext(context);
            
            org.springframework.security.web.context.SecurityContextRepository securityContextRepository = 
                new org.springframework.security.web.context.HttpSessionSecurityContextRepository();
            securityContextRepository.saveContext(context, request, response);

            // Determine redirect URL based on role
            String redirectUrl = "/student/dashboard";
            for (var authority : userDetails.getAuthorities()) {
                if (authority.getAuthority().equals("ROLE_ADMIN")) {
                    redirectUrl = "/admin/dashboard";
                    break;
                }
            }
            
            return "redirect:" + redirectUrl;
        } else {
            model.addAttribute("email", email);
            model.addAttribute("error", "Invalid or expired OTP. Please try again or resend.");
            return "verify-otp";
        }
    }

    @PostMapping("/resend-otp")
    public String resendOtp(@RequestParam("email") String email,
                            RedirectAttributes redirectAttributes) {
        try {
            User user = userService.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("User not found"));

            String otp = otpService.generateAndStoreOtp(user);
            emailService.sendOtpEmail(user.getEmail(), otp, user.getFullName());

            redirectAttributes.addFlashAttribute("success", "A new OTP has been sent to your email.");
            return "redirect:/verify-otp?email=" + email;
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("error", "Failed to resend OTP: " + e.getMessage());
            return "redirect:/verify-otp?email=" + email;
        }
    }

    // ============================================
    // FORGOT PASSWORD FLOW
    // ============================================

    @GetMapping("/forgot-password")
    public String forgotPasswordPage() {
        return "forgot-password";
    }

    @PostMapping("/forgot-password")
    public String forgotPasswordSubmit(@RequestParam("email") String email,
                                       Model model,
                                       RedirectAttributes redirectAttributes) {
        try {
            User user = userService.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("No account found with this email address."));

            String otp = otpService.generateAndStoreOtp(user);
            emailService.sendPasswordResetOtp(user.getEmail(), otp, user.getFullName());

            redirectAttributes.addFlashAttribute("info", "A 6-digit OTP has been sent to your email.");
            return "redirect:/forgot-password/verify?email=" + email;
        } catch (RuntimeException e) {
            model.addAttribute("error", e.getMessage());
            return "forgot-password";
        }
    }

    @GetMapping("/forgot-password/verify")
    public String forgotPasswordVerifyPage(@RequestParam("email") String email, Model model) {
        model.addAttribute("email", email);
        return "forgot-password-verify";
    }

    @PostMapping("/forgot-password/verify")
    public String forgotPasswordVerifyOtp(@RequestParam("email") String email,
                                          @RequestParam("otp") String otp,
                                          Model model,
                                          RedirectAttributes redirectAttributes) {
        if (otpService.validateOtp(email, otp)) {
            // Generate a one-time reset token and store it in the OTP field
            String resetToken = UUID.randomUUID().toString();
            User user = userService.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("User not found"));
            otpService.storeResetToken(user, resetToken);

            return "redirect:/reset-password?email=" + email + "&token=" + resetToken;
        } else {
            model.addAttribute("email", email);
            model.addAttribute("error", "Invalid or expired OTP. Please try again or resend.");
            return "forgot-password-verify";
        }
    }

    @PostMapping("/forgot-password/resend")
    public String forgotPasswordResendOtp(@RequestParam("email") String email,
                                          RedirectAttributes redirectAttributes) {
        try {
            User user = userService.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("User not found"));

            String otp = otpService.generateAndStoreOtp(user);
            emailService.sendPasswordResetOtp(user.getEmail(), otp, user.getFullName());

            redirectAttributes.addFlashAttribute("success", "A new OTP has been sent to your email.");
            return "redirect:/forgot-password/verify?email=" + email;
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("error", "Failed to resend OTP: " + e.getMessage());
            return "redirect:/forgot-password/verify?email=" + email;
        }
    }

    @GetMapping("/reset-password")
    public String resetPasswordPage(@RequestParam("email") String email,
                                    @RequestParam("token") String token,
                                    Model model) {
        User user = userService.findByEmail(email).orElse(null);
        if (user == null || user.getOtp() == null || !user.getOtp().equals(token)) {
            model.addAttribute("error", "Invalid or expired reset link. Please try again.");
            return "forgot-password";
        }

        model.addAttribute("email", email);
        model.addAttribute("token", token);
        return "reset-password";
    }

    @PostMapping("/reset-password")
    public String resetPassword(@RequestParam("email") String email,
                                @RequestParam("token") String token,
                                @RequestParam("password") String password,
                                @RequestParam("confirmPassword") String confirmPassword,
                                Model model,
                                RedirectAttributes redirectAttributes) {
        User user = userService.findByEmail(email).orElse(null);
        if (user == null || user.getOtp() == null || !user.getOtp().equals(token)) {
            model.addAttribute("error", "Invalid or expired reset link. Please try again.");
            return "forgot-password";
        }

        if (!password.equals(confirmPassword)) {
            model.addAttribute("email", email);
            model.addAttribute("token", token);
            model.addAttribute("error", "Passwords do not match!");
            return "reset-password";
        }

        if (password.length() < 6) {
            model.addAttribute("email", email);
            model.addAttribute("token", token);
            model.addAttribute("error", "Password must be at least 6 characters.");
            return "reset-password";
        }

        userService.updatePassword(email, password);
        redirectAttributes.addFlashAttribute("success", "Password reset successfully! You can now log in with your new password.");
        return "redirect:/login?passwordReset=true";
    }

    // ============================================
    // 2FA LOGIN FLOW
    // ============================================

    @PostMapping("/login-step1")
    public String loginStep1(@RequestParam("username") String email,
                             @RequestParam("password") String password,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        if (userService.validateCredentials(email, password)) {
            User user = userService.findByEmail(email).get();

            if (!user.isEnabled()) {
                String otp = otpService.generateAndStoreOtp(user);
                emailService.sendOtpEmail(user.getEmail(), otp, user.getFullName());
                redirectAttributes.addFlashAttribute("error", "Your account is not verified. Please check your email for the OTP.");
                return "redirect:/verify-otp?email=" + email;
            }

            String otp = otpService.generateAndStoreOtp(user);
            emailService.sendOtpEmail(user.getEmail(), otp, user.getFullName());

            redirectAttributes.addFlashAttribute("info", "A 6-digit login OTP has been sent to your email.");
            return "redirect:/login-verify?email=" + email;
        } else {
            redirectAttributes.addFlashAttribute("error", "Invalid email or password. Please try again.");
            return "redirect:/login?error=true";
        }
    }

    @GetMapping("/login-verify")
    public String loginVerifyPage(@RequestParam("email") String email, Model model) {
        model.addAttribute("email", email);
        return "login-verify";
    }

    @PostMapping("/login-verify")
    public String loginVerifyOtp(@RequestParam("email") String email,
                                 @RequestParam("otp") String otp,
                                 HttpServletRequest request,
                                 jakarta.servlet.http.HttpServletResponse response,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {
        if (otpService.validateOtp(email, otp)) {
            otpService.clearOtp(userService.findByEmail(email).get());

            UserDetails userDetails = userDetailsService.loadUserByUsername(email);
            Authentication auth = new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
            
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(auth);
            SecurityContextHolder.setContext(context);
            
            org.springframework.security.web.context.SecurityContextRepository securityContextRepository = 
                new org.springframework.security.web.context.HttpSessionSecurityContextRepository();
            securityContextRepository.saveContext(context, request, response);

            String redirectUrl = "/student/dashboard";
            for (var authority : userDetails.getAuthorities()) {
                if (authority.getAuthority().equals("ROLE_ADMIN")) {
                    redirectUrl = "/admin/dashboard";
                    break;
                }
            }
            return "redirect:" + redirectUrl;
        } else {
            model.addAttribute("email", email);
            model.addAttribute("error", "Invalid or expired OTP. Please try again or resend.");
            return "login-verify";
        }
    }

    @PostMapping("/login-resend")
    public String loginResendOtp(@RequestParam("email") String email,
                                 RedirectAttributes redirectAttributes) {
        try {
            User user = userService.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("User not found"));

            String otp = otpService.generateAndStoreOtp(user);
            emailService.sendOtpEmail(user.getEmail(), otp, user.getFullName());

            redirectAttributes.addFlashAttribute("success", "A new OTP has been sent to your email.");
            return "redirect:/login-verify?email=" + email;
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("error", "Failed to resend OTP: " + e.getMessage());
            return "redirect:/login-verify?email=" + email;
        }
    }
}
