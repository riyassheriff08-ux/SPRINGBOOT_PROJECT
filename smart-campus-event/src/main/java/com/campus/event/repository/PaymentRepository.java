package com.campus.event.repository;

import com.campus.event.entity.Payment;
import com.campus.event.entity.User;
import com.campus.event.entity.Event;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByRazorpayOrderId(String razorpayOrderId);
    List<Payment> findByUser(User user);
    List<Payment> findByEvent(Event event);
    Optional<Payment> findByUserAndEvent(User user, Event event);
}
