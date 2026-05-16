package com.campus.event.repository;

import com.campus.event.entity.Registration;
import com.campus.event.entity.User;
import com.campus.event.entity.Event;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RegistrationRepository extends JpaRepository<Registration, Long> {

    List<Registration> findByUser(User user);

    List<Registration> findByEvent(Event event);

    Optional<Registration> findByUserAndEvent(User user, Event event);

    boolean existsByUserAndEvent(User user, Event event);

    @Query("SELECT COUNT(r) FROM Registration r WHERE r.event = :event")
    long countByEvent(@Param("event") Event event);

    @Query("SELECT r.event.category FROM Registration r WHERE r.user = :user GROUP BY r.event.category ORDER BY COUNT(r) DESC")
    List<String> findTopCategoriesByUser(@Param("user") User user);

    @Query("SELECT COUNT(r) FROM Registration r")
    long countTotalRegistrations();
}
