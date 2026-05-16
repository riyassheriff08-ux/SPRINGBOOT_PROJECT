package com.campus.event.scheduler;

import com.campus.event.entity.Event;
import com.campus.event.repository.EventRepository;
import com.campus.event.service.RegistrationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component
public class EventReminderScheduler {

    private static final Logger logger = LoggerFactory.getLogger(EventReminderScheduler.class);

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private RegistrationService registrationService;

    /**
     * This scheduled task runs automatically in the background.
     * fixedRate = 3600000 means it runs every 1 hour (3,600,000 milliseconds).
     */
    @Scheduled(fixedRate = 3600000)
    public void scheduleEventReminders() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime tomorrow = now.plusDays(1);
        
        // Find all active events happening between now and exactly 24 hours from now
        List<Event> upcomingEvents = eventRepository.findUpcomingEvents(now, tomorrow);
        
        int totalRemindersSent = 0;
        for (Event event : upcomingEvents) {
            // sendReminders() internally checks if the reminder was already sent to avoid spam
            int sentForEvent = registrationService.sendReminders(event.getId());
            totalRemindersSent += sentForEvent;
        }
        
        if (totalRemindersSent > 0) {
            logger.info("⏰ [SCHEDULER] Automatically sent {} reminder emails for upcoming events.", totalRemindersSent);
            System.out.println("==========================================");
            System.out.println("⏰ [SCHEDULER] Automatically sent " + totalRemindersSent + " reminder emails to candidates!");
            System.out.println("==========================================");
        }
    }
}
