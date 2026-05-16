package com.campus.event.dto;

import jakarta.validation.constraints.*;

public class FeedbackDto {

    @NotNull(message = "Event ID is required")
    private Long eventId;

    @Min(1) @Max(5)
    private int rating;

    private String comment;

    // Getters and Setters
    public Long getEventId() { return eventId; }
    public void setEventId(Long eventId) { this.eventId = eventId; }

    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
}
