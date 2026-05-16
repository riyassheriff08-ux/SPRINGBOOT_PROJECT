package com.campus.event.service;

import com.campus.event.dto.FeedbackDto;
import com.campus.event.entity.Event;
import com.campus.event.entity.Feedback;
import com.campus.event.entity.User;
import com.campus.event.repository.FeedbackRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class FeedbackService {

    @Autowired
    private FeedbackRepository feedbackRepository;

    @Autowired
    private EventService eventService;

    public Feedback submitFeedback(User user, FeedbackDto dto) {
        Event event = eventService.getEventById(dto.getEventId());

        if (feedbackRepository.existsByUserAndEvent(user, event)) {
            throw new RuntimeException("You have already submitted feedback for this event.");
        }

        Feedback feedback = new Feedback(user, event, dto.getRating(), dto.getComment());
        return feedbackRepository.save(feedback);
    }

    public List<Feedback> getEventFeedbacks(Event event) {
        return feedbackRepository.findByEvent(event);
    }

    public Double getAverageRating(Event event) {
        Double avg = feedbackRepository.findAverageRatingByEvent(event);
        return avg != null ? Math.round(avg * 10.0) / 10.0 : 0.0;
    }

    public boolean hasUserSubmittedFeedback(User user, Event event) {
        return feedbackRepository.existsByUserAndEvent(user, event);
    }
}
