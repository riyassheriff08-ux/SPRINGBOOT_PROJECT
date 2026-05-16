package com.campus.event.controller;

import com.campus.event.dto.EventDto;
import com.campus.event.entity.Event;
import com.campus.event.entity.Feedback;
import com.campus.event.service.*;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/admin")
public class AdminController {

    @Autowired
    private EventService eventService;

    @Autowired
    private UserService userService;

    @Autowired
    private RegistrationService registrationService;

    @Autowired
    private FeedbackService feedbackService;

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        long totalEvents = eventService.countEvents();
        long totalUsers = userService.countUsers();
        long totalRegistrations = registrationService.countTotalRegistrations();
        List<Event> popularEvents = eventService.getPopularEvents();
        List<Event> upcomingEvents = eventService.getUpcomingEvents();
        List<Event> allEvents = eventService.getAllEvents();

        if (popularEvents.size() > 5) {
            popularEvents = popularEvents.subList(0, 5);
        }

        model.addAttribute("totalEvents", totalEvents);
        model.addAttribute("totalUsers", totalUsers);
        model.addAttribute("totalRegistrations", totalRegistrations);
        model.addAttribute("popularEvents", popularEvents);
        model.addAttribute("upcomingEvents", upcomingEvents);
        model.addAttribute("allEvents", allEvents);

        return "admin/dashboard";
    }

    @GetMapping("/events")
    public String manageEvents(@RequestParam(required = false) String search, Model model) {
        List<Event> events;
        if (search != null && !search.isBlank()) {
            events = eventService.searchEvents(search);
            model.addAttribute("search", search);
        } else {
            events = eventService.getAllEvents();
        }
        model.addAttribute("events", events);
        return "admin/events";
    }

    @GetMapping("/events/new")
    public String newEventForm(Model model) {
        model.addAttribute("event", new EventDto());
        model.addAttribute("categories", List.of("Technology", "Workshop", "Cultural", "Business", "Sports", "Seminar", "Other"));
        return "admin/event-form";
    }

    @PostMapping("/events/save")
    public String saveEvent(@Valid @ModelAttribute("event") EventDto eventDto,
                            BindingResult result,
                            Model model,
                            RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            model.addAttribute("categories", List.of("Technology", "Workshop", "Cultural", "Business", "Sports", "Seminar", "Other"));
            return "admin/event-form";
        }

        try {
            if (eventDto.getId() != null) {
                eventService.updateEvent(eventDto.getId(), eventDto);
                redirectAttributes.addFlashAttribute("success", "Event updated successfully!");
            } else {
                eventService.createEvent(eventDto);
                redirectAttributes.addFlashAttribute("success", "Event created successfully!");
            }
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/admin/events";
    }

    @GetMapping("/events/edit/{id}")
    public String editEventForm(@PathVariable Long id, Model model) {
        Event event = eventService.getEventById(id);
        EventDto dto = new EventDto();
        dto.setId(event.getId());
        dto.setName(event.getName());
        dto.setDescription(event.getDescription());
        dto.setCategory(event.getCategory());
        dto.setVenue(event.getVenue());
        dto.setGoogleMapsUrl(event.getGoogleMapsUrl());
        dto.setDepartment(event.getDepartment());
        dto.setEventDate(event.getEventDate());
        dto.setEndDate(event.getEndDate());
        dto.setMaxSeats(event.getMaxSeats());
        dto.setOrganizer(event.getOrganizer());
        dto.setImageUrl(event.getImageUrl());
        dto.setPaid(event.isPaid());
        dto.setPrice(event.getPrice());
        dto.setEventType(event.getEventType());

        model.addAttribute("event", dto);
        model.addAttribute("categories", List.of("Technology", "Workshop", "Cultural", "Business", "Sports", "Seminar", "Other"));
        return "admin/event-form";
    }

    @PostMapping("/events/delete/{id}")
    public String deleteEvent(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            eventService.deleteEvent(id);
            redirectAttributes.addFlashAttribute("success", "Event deleted successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to delete event: " + e.getMessage());
        }
        return "redirect:/admin/events";
    }

    @PostMapping("/events/toggle/{id}")
    public String toggleEvent(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        eventService.toggleEventStatus(id);
        redirectAttributes.addFlashAttribute("success", "Event status toggled!");
        return "redirect:/admin/events";
    }

    @GetMapping("/events/{id}/feedback")
    public String viewFeedback(@PathVariable Long id, Model model) {
        Event event = eventService.getEventById(id);
        List<Feedback> feedbacks = feedbackService.getEventFeedbacks(event);
        Double avgRating = feedbackService.getAverageRating(event);

        model.addAttribute("event", event);
        model.addAttribute("feedbacks", feedbacks);
        model.addAttribute("avgRating", avgRating);
        return "admin/feedback";
    }

    @PostMapping("/events/{id}/reminders")
    public String sendReminders(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            int count = registrationService.sendReminders(id);
            if (count > 0) {
                redirectAttributes.addFlashAttribute("success", "Successfully sent " + count + " reminder(s) to candidates!");
            } else {
                redirectAttributes.addFlashAttribute("info", "No new reminders to send. All registered candidates have already received a reminder.");
            }
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to send reminders: " + e.getMessage());
        }
        return "redirect:/admin/events";
    }
}
