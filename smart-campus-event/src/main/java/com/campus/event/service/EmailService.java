package com.campus.event.service;

import com.campus.event.entity.Event;
import com.campus.event.entity.Registration;
import com.campus.event.entity.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class EmailService {

    private static final Logger logger = LoggerFactory.getLogger(EmailService.class);

    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Value("${spring.mail.username:noreply@campus.com}")
    private String fromEmail;

    /**
     * Send registration confirmation email to student.
     */
    @Async
    public void sendRegistrationConfirmation(User user, Event event, Registration registration) {
        try {
            if (mailSender == null) {
                logger.warn("Mail sender not configured. Skipping email for user: {}", user.getEmail());
                return;
            }

            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(user.getEmail());
            message.setSubject("✅ Registration Confirmed - " + event.getName());
            message.setText(String.format(
                "Dear %s,\n\n" +
                "You have successfully registered for the following event:\n\n" +
                "📌 Event: %s\n" +
                "📅 Date: %s\n" +
                "📍 Venue: %s\n" +
                "🎫 Registration ID: %d\n\n" +
                "Please show your QR code at the venue entrance for entry.\n\n" +
                "Thank you,\nSmart Campus Event Management System",
                user.getFullName(),
                event.getName(),
                event.getEventDate().toString(),
                event.getVenue(),
                registration.getId()
            ));

            mailSender.send(message);
            logger.info("Registration confirmation email sent to: {}", user.getEmail());
        } catch (Exception e) {
            logger.error("Failed to send registration email to {}: {}", user.getEmail(), e.getMessage());
        }
    }

    /**
     * Send event reminder email to student.
     */
    @Async
    public void sendEventReminder(User user, Event event, String timeframe) {
        try {
            if (mailSender == null) {
                logger.warn("Mail sender not configured. Skipping reminder for user: {}", user.getEmail());
                return;
            }

            String subject = "⏰ Reminder: " + event.getName();
            String timeframeText;
            if (timeframe.equals("24h")) {
                timeframeText = "Happening Tomorrow!";
            } else if (timeframe.equals("1h")) {
                timeframeText = "Starts in 1 Hour!";
            } else {
                timeframeText = "Happening Soon!";
            }
            
            if (timeframe.equals("24h")) {
                subject += " is Tomorrow!";
            } else if (timeframe.equals("1h")) {
                subject += " Starts in 1 Hour!";
            } else {
                subject += " - Event Details";
            }

            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(user.getEmail());
            message.setSubject(subject);
            message.setText(String.format(
                "Dear %s,\n\n" +
                "This is a friendly reminder that the following event is %s:\n\n" +
                "📌 Event: %s\n" +
                "📅 Date: %s\n" +
                "📍 Venue: %s\n\n" +
                "Don't forget to bring your QR code for entry!\n\n" +
                "See you there!\nSmart Campus Event Management System",
                user.getFullName(),
                timeframeText.toLowerCase(),
                event.getName(),
                event.getEventDate().toString(),
                event.getVenue()
            ));

            mailSender.send(message);
            logger.info("{} reminder email sent to: {}", timeframe, user.getEmail());
        } catch (Exception e) {
            logger.error("Failed to send {} reminder email to {}: {}", timeframe, user.getEmail(), e.getMessage());
        }
    }

    /**
     * Notify admin about new registration.
     */
    @Async
    public void notifyAdminNewRegistration(String adminEmail, User student, Event event) {
        try {
            if (mailSender == null) {
                logger.warn("Mail sender not configured. Skipping admin notification.");
                return;
            }

            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(adminEmail);
            message.setSubject("📢 New Registration - " + event.getName());
            message.setText(String.format(
                "New Registration Alert!\n\n" +
                "👤 Student: %s (%s)\n" +
                "📌 Event: %s\n" +
                "📊 Total Registrations: %d / %d\n" +
                "📅 Event Date: %s\n\n" +
                "Smart Campus Event Management System",
                student.getFullName(),
                student.getEmail(),
                event.getName(),
                event.getRegisteredCount() + 1,
                event.getMaxSeats(),
                event.getEventDate().toString()
            ));

            mailSender.send(message);
            logger.info("Admin notification sent for new registration: {} -> {}", student.getEmail(), event.getName());
        } catch (Exception e) {
            logger.error("Failed to send admin notification: {}", e.getMessage());
        }
    }

    /**
     * Send payment confirmation email.
     */
    @Async
    public void sendPaymentConfirmation(User user, Event event, String paymentId, double amount) {
        try {
            if (mailSender == null) {
                logger.warn("Mail sender not configured. Skipping payment email.");
                return;
            }

            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(user.getEmail());
            message.setSubject("💳 Payment Successful - " + event.getName());
            message.setText(String.format(
                "Dear %s,\n\n" +
                "Your payment has been successfully processed!\n\n" +
                "📌 Event: %s\n" +
                "💰 Amount: ₹%.2f\n" +
                "🔖 Payment ID: %s\n\n" +
                "Your registration is now confirmed.\n\n" +
                "Thank you,\nSmart Campus Event Management System",
                user.getFullName(),
                event.getName(),
                amount,
                paymentId
            ));

            mailSender.send(message);
            logger.info("Payment confirmation email sent to: {}", user.getEmail());
        } catch (Exception e) {
            logger.error("Failed to send payment confirmation email: {}", e.getMessage());
        }
    }

    /**
     * Send OTP verification email to user during registration.
     */
    @Async
    public void sendOtpEmail(String toEmail, String otp, String fullName) {
        try {
            if (mailSender == null) {
                logger.warn("Mail sender not configured. Skipping OTP email for: {}", toEmail);
                return;
            }

            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(toEmail);
            message.setSubject("🔐 Email Verification OTP - Smart Campus Events");
            message.setText(String.format(
                "Dear %s,\n\n" +
                "Welcome to Smart Campus Event Management System!\n\n" +
                "Your OTP for email verification is:\n\n" +
                "    ✉️  %s\n\n" +
                "⏰ This OTP is valid for 5 minutes only.\n\n" +
                "If you did not register for an account, please ignore this email.\n\n" +
                "Thank you,\nSmart Campus Event Management System",
                fullName,
                otp
            ));

            mailSender.send(message);
            logger.info("OTP email sent to: {}", toEmail);
        } catch (Exception e) {
            logger.error("Failed to send OTP email to {}: {}", toEmail, e.getMessage());
        }
    }

    /**
     * Send OTP for password reset.
     */
    @Async
    public void sendPasswordResetOtp(String toEmail, String otp, String fullName) {
        try {
            if (mailSender == null) {
                logger.warn("Mail sender not configured. Skipping password reset OTP for: {}", toEmail);
                return;
            }

            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(toEmail);
            message.setSubject("🔑 Password Reset OTP - Smart Campus Events");
            message.setText(String.format(
                "Dear %s,\n\n" +
                "We received a request to reset your password.\n\n" +
                "Your OTP for password reset is:\n\n" +
                "    🔑  %s\n\n" +
                "⏰ This OTP is valid for 5 minutes only.\n\n" +
                "If you did not request a password reset, please ignore this email.\n\n" +
                "Thank you,\nSmart Campus Event Management System",
                fullName,
                otp
            ));

            mailSender.send(message);
            logger.info("Password reset OTP email sent to: {}", toEmail);
        } catch (Exception e) {
            logger.error("Failed to send password reset OTP to {}: {}", toEmail, e.getMessage());
        }
    }
}
