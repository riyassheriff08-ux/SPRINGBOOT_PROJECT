package com.campus.event.service;

import com.campus.event.entity.Event;
import com.campus.event.entity.Registration;
import com.campus.event.entity.User;
import com.campus.event.exception.DuplicateRegistrationException;
import com.campus.event.exception.EventFullException;
import com.campus.event.repository.RegistrationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class RegistrationService {

    @Autowired
    private RegistrationRepository registrationRepository;

    @Autowired
    private EventService eventService;

    @Autowired
    private UserService userService;

    @Autowired
    private QRCodeService qrCodeService;

    @Autowired
    private EmailService emailService;

    @Transactional
    public Registration registerForEvent(User user, Event event) {
        // Check for duplicate registration
        if (registrationRepository.existsByUserAndEvent(user, event)) {
            throw new DuplicateRegistrationException("You are already registered for this event.");
        }

        // Check seat availability
        if (event.getRegisteredCount() >= event.getMaxSeats()) {
            throw new EventFullException("Sorry, this event is full. No seats available.");
        }

        Registration registration = new Registration(user, event);
        Registration saved = registrationRepository.save(registration);

        // Generate QR code for event entry
        String qrCode = qrCodeService.generateQRCodeBase64(
                saved.getId(), user.getId(), event.getId(), event.getName());
        saved.setQrCode(qrCode);
        registrationRepository.save(saved);

        // Update event registration count
        eventService.incrementRegistrationCount(event);

        // Update user attended count and badge
        user.setEventsAttended(user.getEventsAttended() + 1);
        userService.updateBadge(user);

        // Send confirmation email
        emailService.sendRegistrationConfirmation(user, event, saved);

        // Notify admin
        emailService.notifyAdminNewRegistration("admin@campus.com", user, event);

        return saved;
    }

    @Transactional
    public Registration registerForPaidEvent(User user, Event event, String paymentId) {
        // Check for duplicate registration
        if (registrationRepository.existsByUserAndEvent(user, event)) {
            throw new DuplicateRegistrationException("You are already registered for this event.");
        }

        Registration registration = new Registration(user, event);
        registration.setPaymentId(paymentId);
        registration.setPaymentStatus("SUCCESS");
        Registration saved = registrationRepository.save(registration);

        // Generate QR code
        String qrCode = qrCodeService.generateQRCodeBase64(
                saved.getId(), user.getId(), event.getId(), event.getName());
        saved.setQrCode(qrCode);
        registrationRepository.save(saved);

        // Update counts
        eventService.incrementRegistrationCount(event);
        user.setEventsAttended(user.getEventsAttended() + 1);
        userService.updateBadge(user);

        // Emails
        emailService.sendRegistrationConfirmation(user, event, saved);
        emailService.sendPaymentConfirmation(user, event, paymentId, event.getPrice());
        emailService.notifyAdminNewRegistration("admin@campus.com", user, event);

        return saved;
    }

    @Transactional
    public void cancelRegistration(User user, Event event) {
        Registration registration = registrationRepository.findByUserAndEvent(user, event)
                .orElseThrow(() -> new RuntimeException("Registration not found."));

        registrationRepository.delete(registration);
        eventService.decrementRegistrationCount(event);
    }

    public List<Registration> getUserRegistrations(User user) {
        return registrationRepository.findByUser(user);
    }

    public List<Event> getUserRegisteredEvents(User user) {
        return registrationRepository.findByUser(user).stream()
                .map(Registration::getEvent)
                .collect(Collectors.toList());
    }

    public boolean isUserRegistered(User user, Event event) {
        return registrationRepository.existsByUserAndEvent(user, event);
    }

    public Optional<Registration> getRegistration(User user, Event event) {
        return registrationRepository.findByUserAndEvent(user, event);
    }

    public long countTotalRegistrations() {
        return registrationRepository.countTotalRegistrations();
    }

    public List<String> getTopCategoriesForUser(User user) {
        return registrationRepository.findTopCategoriesByUser(user);
    }

    public void markCertificateGenerated(Registration registration) {
        registration.setCertificateGenerated(true);
        registrationRepository.save(registration);
    }

    @Transactional
    public int sendReminders(Long eventId) {
        Event event = eventService.getEventById(eventId);
        List<Registration> registrations = registrationRepository.findByEvent(event);
        int count = 0;
        for (Registration r : registrations) {
            if (!r.isReminder24hSent()) {
                emailService.sendEventReminder(r.getUser(), event, "24h");
                r.setReminder24hSent(true);
                registrationRepository.save(r);
                count++;
            }
        }
        return count;
    }
}
