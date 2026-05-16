package com.campus.event.service;

import com.campus.event.dto.EventDto;
import com.campus.event.entity.Event;
import com.campus.event.entity.Registration;
import com.campus.event.exception.ResourceNotFoundException;
import com.campus.event.repository.EventRepository;
import com.campus.event.repository.RegistrationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class EventService {

    private static final Logger logger = LoggerFactory.getLogger(EventService.class);

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private RegistrationRepository registrationRepository;

    @Autowired
    private EmailService emailService;

    public List<Event> getAllActiveEvents() {
        return eventRepository.findByActiveTrue();
    }

    public List<Event> getAllEvents() {
        return eventRepository.findAll();
    }

    public Event getEventById(Long id) {
        return eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + id));
    }

    public Event createEvent(EventDto dto) {
        Event event = new Event();
        mapDtoToEvent(dto, event);
        event.setActive(true);
        return eventRepository.save(event);
    }

    public Event updateEvent(Long id, EventDto dto) {
        Event event = getEventById(id);
        mapDtoToEvent(dto, event);
        return eventRepository.save(event);
    }

    private void mapDtoToEvent(EventDto dto, Event event) {
        event.setName(dto.getName());
        event.setDescription(dto.getDescription());
        event.setCategory(dto.getCategory());
        event.setVenue(dto.getVenue());
        event.setGoogleMapsUrl(dto.getGoogleMapsUrl());
        event.setDepartment(dto.getDepartment());
        event.setEventDate(dto.getEventDate());
        event.setEndDate(dto.getEndDate());
        event.setMaxSeats(dto.getMaxSeats());
        event.setOrganizer(dto.getOrganizer());
        event.setPaid(dto.isPaid());
        event.setPrice(dto.getPrice());
        event.setEventType(dto.getEventType());
        if (dto.getImageUrl() != null && !dto.getImageUrl().isBlank()) {
            event.setImageUrl(dto.getImageUrl());
        }
    }

    public void deleteEvent(Long id) {
        Event event = getEventById(id);
        eventRepository.delete(event);
    }

    public void toggleEventStatus(Long id) {
        Event event = getEventById(id);
        event.setActive(!event.isActive());
        eventRepository.save(event);
    }

    public List<Event> searchEvents(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return getAllActiveEvents();
        }
        return eventRepository.searchEvents(keyword);
    }

    public List<Event> getEventsByCategory(String category) {
        if (category == null || category.isBlank() || category.equals("All")) {
            return getAllActiveEvents();
        }
        return eventRepository.findByCategory(category);
    }

    public List<Event> getUpcomingEvents() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime next24Hours = now.plusHours(24);
        return eventRepository.findUpcomingEvents(now, next24Hours);
    }

    public List<Event> getPopularEvents() {
        return eventRepository.findPopularEvents(LocalDateTime.now());
    }

    public List<String> getAllCategories() {
        return eventRepository.findAllCategories();
    }

    public List<Event> getRecommendedEvents(String category, Long excludeEventId) {
        return eventRepository.findRecommendedEvents(category, excludeEventId, LocalDateTime.now());
    }

    public void incrementRegistrationCount(Event event) {
        event.setRegisteredCount(event.getRegisteredCount() + 1);
        eventRepository.save(event);
    }

    public void decrementRegistrationCount(Event event) {
        if (event.getRegisteredCount() > 0) {
            event.setRegisteredCount(event.getRegisteredCount() - 1);
            eventRepository.save(event);
        }
    }

    /**
     * Smart Event Reminder - runs every 30 minutes.
     * Sends email reminders at 24h and 1h intervals.
     */
    @Scheduled(fixedRate = 1800000)
    public void sendEventReminders() {
        LocalDateTime now = LocalDateTime.now();
        
        // 1. Check for 24-hour reminders (Events starting in 23-25 hours)
        LocalDateTime start24h = now.plusHours(23);
        LocalDateTime end24h = now.plusHours(25);
        List<Event> events24h = eventRepository.findUpcomingEvents(start24h, end24h);
        
        for (Event event : events24h) {
            List<Registration> registrations = registrationRepository.findByEvent(event);
            for (Registration reg : registrations) {
                if (!reg.isReminder24hSent()) {
                    emailService.sendEventReminder(reg.getUser(), event, "24h");
                    reg.setReminder24hSent(true);
                    registrationRepository.save(reg);
                }
            }
        }

        // 2. Check for 1-hour reminders (Events starting in 0-2 hours)
        LocalDateTime start1h = now;
        LocalDateTime end1h = now.plusHours(2);
        List<Event> events1h = eventRepository.findUpcomingEvents(start1h, end1h);
        
        for (Event event : events1h) {
            List<Registration> registrations = registrationRepository.findByEvent(event);
            for (Registration reg : registrations) {
                if (!reg.isReminder1hSent()) {
                    emailService.sendEventReminder(reg.getUser(), event, "1h");
                    reg.setReminder1hSent(true);
                    registrationRepository.save(reg);
                }
            }
        }
        
        if (!events24h.isEmpty() || !events1h.isEmpty()) {
            logger.info("📢 Processed reminders for {} upcoming events.", events24h.size() + events1h.size());
        }
    }

    public long countEvents() {
        return eventRepository.count();
    }

    public List<Event> filterEvents(String category, String department, String type, String paidFilter) {
        List<Event> events = getAllActiveEvents();
        if (category != null && !category.isBlank() && !category.equals("All")) {
            events = events.stream().filter(e -> e.getCategory().equals(category)).toList();
        }
        if (department != null && !department.isBlank() && !department.equals("All")) {
            events = events.stream().filter(e -> department.equals(e.getDepartment())).toList();
        }
        if (type != null && !type.isBlank() && !type.equals("All")) {
            events = events.stream().filter(e -> type.equals(e.getEventType())).toList();
        }
        if (paidFilter != null && !paidFilter.isBlank() && !paidFilter.equals("All")) {
            boolean isPaid = paidFilter.equals("Paid");
            events = events.stream().filter(e -> e.isPaid() == isPaid).toList();
        }
        return events;
    }
}
