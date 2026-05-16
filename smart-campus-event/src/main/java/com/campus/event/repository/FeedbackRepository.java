package com.campus.event.repository;

import com.campus.event.entity.Feedback;
import com.campus.event.entity.Event;
import com.campus.event.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FeedbackRepository extends JpaRepository<Feedback, Long> {

    List<Feedback> findByEvent(Event event);

    List<Feedback> findByUser(User user);

    boolean existsByUserAndEvent(User user, Event event);

    @Query("SELECT AVG(f.rating) FROM Feedback f WHERE f.event = :event")
    Double findAverageRatingByEvent(@Param("event") Event event);
}
