package com.campus.event.controller;

import com.campus.event.entity.Event;
import com.campus.event.entity.Feedback;
import com.campus.event.entity.Registration;
import com.campus.event.entity.User;
import com.campus.event.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/events")
public class EventController {

    @Autowired
    private EventService eventService;

    @Autowired
    private RegistrationService registrationService;

    @Autowired
    private FeedbackService feedbackService;

    @Autowired
    private UserService userService;

    private User getCurrentUser(Authentication authentication) {
        return userService.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    @GetMapping
    public String listEvents(@RequestParam(required = false) String search,
                             @RequestParam(required = false) String category,
                             @RequestParam(required = false) String department,
                             @RequestParam(required = false) String type,
                             @RequestParam(required = false) String paid,
                             Authentication authentication,
                             Model model) {
        User user = getCurrentUser(authentication);
        List<Event> events;

        if (search != null && !search.isBlank()) {
            events = eventService.searchEvents(search);
            model.addAttribute("search", search);
        } else if (category != null || department != null || type != null || paid != null) {
            events = eventService.filterEvents(category, department, type, paid);
            model.addAttribute("selectedCategory", category);
            model.addAttribute("selectedDepartment", department);
            model.addAttribute("selectedType", type);
            model.addAttribute("selectedPaid", paid);
        } else {
            events = eventService.getAllActiveEvents();
        }

        List<String> categories = eventService.getAllCategories();

        model.addAttribute("events", events);
        model.addAttribute("categories", categories);
        model.addAttribute("user", user);

        return "events/list";
    }

    @GetMapping("/{id}")
    public String eventDetails(@PathVariable Long id,
                                Authentication authentication,
                                Model model) {
        User user = getCurrentUser(authentication);
        Event event = eventService.getEventById(id);
        boolean isRegistered = registrationService.isUserRegistered(user, event);
        List<Feedback> feedbacks = feedbackService.getEventFeedbacks(event);
        Double avgRating = feedbackService.getAverageRating(event);
        boolean hasFeedback = feedbackService.hasUserSubmittedFeedback(user, event);

        // Get QR code if registered
        String qrCode = null;
        if (isRegistered) {
            Optional<Registration> reg = registrationService.getRegistration(user, event);
            if (reg.isPresent()) {
                qrCode = reg.get().getQrCode();
            }
        }

        // Recommended events
        List<Event> recommended = eventService.getRecommendedEvents(event.getCategory(), event.getId());
        if (recommended.size() > 3) {
            recommended = recommended.subList(0, 3);
        }

        model.addAttribute("event", event);
        model.addAttribute("user", user);
        model.addAttribute("isRegistered", isRegistered);
        model.addAttribute("feedbacks", feedbacks);
        model.addAttribute("avgRating", avgRating);
        model.addAttribute("hasFeedback", hasFeedback);
        model.addAttribute("recommended", recommended);
        model.addAttribute("qrCode", qrCode);

        return "events/details";
    }

    @PostMapping("/{id}/register")
    public String registerForEvent(@PathVariable Long id,
                                    Authentication authentication,
                                    RedirectAttributes redirectAttributes) {
        User user = getCurrentUser(authentication);
        Event event = eventService.getEventById(id);

        // If paid event, redirect to payment
        if (event.isPaid() && event.getPrice() > 0) {
            return "redirect:/payment/checkout/" + id;
        }

        try {
            registrationService.registerForEvent(user, event);
            redirectAttributes.addFlashAttribute("success", "Successfully registered for " + event.getName() + "! Check your email for confirmation.");
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/events/" + id;
    }

    @PostMapping("/{id}/cancel")
    public String cancelRegistration(@PathVariable Long id,
                                      Authentication authentication,
                                      RedirectAttributes redirectAttributes) {
        User user = getCurrentUser(authentication);
        Event event = eventService.getEventById(id);

        try {
            registrationService.cancelRegistration(user, event);
            redirectAttributes.addFlashAttribute("success", "Registration cancelled successfully.");
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/events/" + id;
    }

    @GetMapping("/calendar")
    public String calendarView(Authentication authentication, Model model) {
        User user = getCurrentUser(authentication);
        List<Event> events = eventService.getAllActiveEvents();
        model.addAttribute("events", events);
        model.addAttribute("user", user);
        return "events/calendar";
    }
}
