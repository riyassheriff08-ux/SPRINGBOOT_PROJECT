package com.campus.event.repository;

import com.campus.event.entity.Event;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface EventRepository extends JpaRepository<Event, Long> {

    List<Event> findByActiveTrue();

    List<Event> findByCategory(String category);

    List<Event> findByNameContainingIgnoreCase(String name);

    @Query("SELECT e FROM Event e WHERE e.eventDate BETWEEN :start AND :end AND e.active = true")
    List<Event> findUpcomingEvents(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT e FROM Event e WHERE e.active = true AND e.eventDate > :now ORDER BY e.registeredCount DESC")
    List<Event> findPopularEvents(@Param("now") LocalDateTime now);

    @Query("SELECT e FROM Event e WHERE e.active = true AND " +
           "(LOWER(e.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(e.description) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(e.category) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    List<Event> searchEvents(@Param("keyword") String keyword);

    @Query("SELECT DISTINCT e.category FROM Event e")
    List<String> findAllCategories();

    @Query("SELECT e FROM Event e WHERE e.category = :category AND e.active = true AND e.id != :eventId AND e.eventDate > :now")
    List<Event> findRecommendedEvents(@Param("category") String category,
                                       @Param("eventId") Long eventId,
                                       @Param("now") LocalDateTime now);
}
