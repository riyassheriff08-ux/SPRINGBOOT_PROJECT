package com.campus.event.controller;

import com.campus.event.dto.FeedbackDto;
import com.campus.event.entity.Event;
import com.campus.event.entity.Registration;
import com.campus.event.entity.User;
import com.campus.event.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/student")
public class StudentController {

    @Autowired
    private UserService userService;

    @Autowired
    private EventService eventService;

    @Autowired
    private RegistrationService registrationService;

    @Autowired
    private FeedbackService feedbackService;

    @Autowired
    private EmailService emailService;

    private User getCurrentUser(Authentication authentication) {
        return userService.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    @GetMapping("/dashboard")
    public String dashboard(Authentication authentication, Model model) {
        User user = getCurrentUser(authentication);
        List<Registration> registrations = registrationService.getUserRegistrations(user);
        List<Event> upcomingEvents = eventService.getUpcomingEvents();

        // Get recommended events based on user's top categories
        List<String> topCategories = registrationService.getTopCategoriesForUser(user);
        List<Event> recommendedEvents;
        if (!topCategories.isEmpty()) {
            recommendedEvents = eventService.getRecommendedEvents(topCategories.get(0), 0L);
        } else {
            recommendedEvents = eventService.getPopularEvents();
        }
        if (recommendedEvents.size() > 4) {
            recommendedEvents = recommendedEvents.subList(0, 4);
        }

        model.addAttribute("user", user);
        model.addAttribute("registrations", registrations);
        model.addAttribute("upcomingEvents", upcomingEvents);
        model.addAttribute("recommendedEvents", recommendedEvents);
        model.addAttribute("totalRegistered", registrations.size());

        return "student/dashboard";
    }

    @GetMapping("/my-events")
    public String myEvents(Authentication authentication, Model model) {
        User user = getCurrentUser(authentication);
        List<Event> registeredEvents = registrationService.getUserRegisteredEvents(user);
        model.addAttribute("user", user);
        model.addAttribute("events", registeredEvents);
        return "student/my-events";
    }

    @PostMapping("/feedback")
    public String submitFeedback(@ModelAttribute FeedbackDto feedbackDto,
                                  Authentication authentication,
                                  RedirectAttributes redirectAttributes) {
        User user = getCurrentUser(authentication);
        try {
            feedbackService.submitFeedback(user, feedbackDto);
            redirectAttributes.addFlashAttribute("success", "Feedback submitted successfully!");
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/events/" + feedbackDto.getEventId();
    }

    @PostMapping("/events/{id}/remind-me")
    public String sendSelfReminder(@PathVariable Long id,
                                   Authentication authentication,
                                   RedirectAttributes redirectAttributes) {
        User user = getCurrentUser(authentication);
        Event event = eventService.getEventById(id);
        
        // Ensure user is actually registered
        if (registrationService.isUserRegistered(user, event)) {
            emailService.sendEventReminder(user, event, "manual");
            redirectAttributes.addFlashAttribute("success", "Reminder email sent to your inbox successfully!");
        } else {
            redirectAttributes.addFlashAttribute("error", "You are not registered for this event.");
        }
        
        return "redirect:/student/dashboard";
    }
}
