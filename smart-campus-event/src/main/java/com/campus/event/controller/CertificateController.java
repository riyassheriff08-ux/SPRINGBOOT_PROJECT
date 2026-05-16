package com.campus.event.controller;

import com.campus.event.entity.Event;
import com.campus.event.entity.Registration;
import com.campus.event.entity.User;
import com.campus.event.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/certificate")
public class CertificateController {

    @Autowired
    private CertificateService certificateService;

    @Autowired
    private EventService eventService;

    @Autowired
    private UserService userService;

    @Autowired
    private RegistrationService registrationService;

    private User getCurrentUser(Authentication authentication) {
        return userService.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    /**
     * Download certificate PDF for a completed event.
     */
    @GetMapping("/download/{eventId}")
    public ResponseEntity<byte[]> downloadCertificate(@PathVariable Long eventId,
                                                       Authentication authentication) {
        User user = getCurrentUser(authentication);
        Event event = eventService.getEventById(eventId);

        // Verify user is registered for the event
        Registration registration = registrationService.getRegistration(user, event)
                .orElseThrow(() -> new RuntimeException("You are not registered for this event."));

        // Generate PDF
        byte[] pdfBytes = certificateService.generateCertificate(user, event);

        // Mark certificate as generated
        registrationService.markCertificateGenerated(registration);

        // Return PDF as download
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition
                .attachment()
                .filename("certificate_" + event.getName().replaceAll("\\s+", "_") + ".pdf")
                .build());

        return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
    }
}
