package com.campus.event.config;

import com.campus.event.entity.Event;
import com.campus.event.entity.User;
import com.campus.event.repository.EventRepository;
import com.campus.event.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Optional;

@Component
public class DataInitializer implements CommandLineRunner {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        // Create or update admin user
        Optional<User> adminOpt = userRepository.findByEmail("admin@campus.com");
        if (adminOpt.isEmpty()) {
            User admin = new User();
            admin.setFullName("Campus Admin");
            admin.setEmail("admin@campus.com");
            admin.setPassword(passwordEncoder.encode("admin123"));
            admin.setDepartment("Administration");
            admin.setRole(User.Role.ADMIN);
            admin.setBadge("🛡️ Admin");
            admin.setEnabled(true);
            userRepository.save(admin);
        } else {
            User admin = adminOpt.get();
            if (!admin.isEnabled()) {
                admin.setEnabled(true);
                userRepository.save(admin);
            }
        }

        // Create or update sample student
        Optional<User> studentOpt = userRepository.findByEmail("student@campus.com");
        if (studentOpt.isEmpty()) {
            User student = new User();
            student.setFullName("John Student");
            student.setEmail("student@campus.com");
            student.setPassword(passwordEncoder.encode("student123"));
            student.setDepartment("Computer Science");
            student.setRole(User.Role.STUDENT);
            student.setBadge("🌟 Newcomer");
            student.setEnabled(true);
            userRepository.save(student);
        } else {
            User student = studentOpt.get();
            if (!student.isEnabled()) {
                student.setEnabled(true);
                userRepository.save(student);
            }
        }

        // Create sample events if none exist
        if (eventRepository.count() == 0) {
            Event e1 = new Event("Tech Hackathon 2026",
                "Join the biggest coding hackathon on campus! Build innovative solutions in 24 hours with teams of 4. Prizes worth $5,000.",
                "Technology", "Innovation Lab - Block A",
                LocalDateTime.now().plusDays(3), 150, "CS Department");
            e1.setImageUrl("https://images.unsplash.com/photo-1504384308090-c894fdcc538d?w=600");
            e1.setDepartment("Computer Science");
            e1.setEventType("Competition");
            e1.setGoogleMapsUrl("https://maps.google.com/?q=Innovation+Lab");
            e1.setPaid(false);
            eventRepository.save(e1);

            Event e2 = new Event("AI & Machine Learning Workshop",
                "Hands-on workshop covering neural networks, deep learning, and practical AI applications. Bring your laptop!",
                "Workshop", "Seminar Hall 2",
                LocalDateTime.now().plusDays(5), 80, "AI Club");
            e2.setImageUrl("https://images.unsplash.com/photo-1485827404703-89b55fcc595e?w=600");
            e2.setDepartment("Computer Science");
            e2.setEventType("Workshop");
            e2.setPaid(true);
            e2.setPrice(299.00);
            eventRepository.save(e2);

            Event e3 = new Event("Annual Cultural Fest - Rhythms",
                "Three days of music, dance, drama, and art. Featuring performances by student artists and guest celebrities.",
                "Cultural", "Main Auditorium",
                LocalDateTime.now().plusDays(7), 500, "Cultural Committee");
            e3.setImageUrl("https://images.unsplash.com/photo-1492684223066-81342ee5ff30?w=600");
            e3.setDepartment("Arts");
            e3.setEventType("Festival");
            e3.setPaid(true);
            e3.setPrice(149.00);
            eventRepository.save(e3);

            Event e4 = new Event("Startup Pitch Competition",
                "Present your startup ideas to a panel of investors and mentors. Top 3 ideas win seed funding!",
                "Business", "Entrepreneurship Cell",
                LocalDateTime.now().plusDays(10), 60, "E-Cell");
            e4.setImageUrl("https://images.unsplash.com/photo-1559136555-9303baea8ebd?w=600");
            e4.setDepartment("Business");
            e4.setEventType("Competition");
            e4.setPaid(false);
            eventRepository.save(e4);

            Event e5 = new Event("Inter-College Sports Meet",
                "Annual sports competition featuring cricket, basketball, football, and athletics.",
                "Sports", "University Stadium",
                LocalDateTime.now().plusDays(14), 300, "Sports Committee");
            e5.setImageUrl("https://images.unsplash.com/photo-1461896836934-bd45ba8a0591?w=600");
            e5.setDepartment("Sports");
            e5.setEventType("Sports");
            e5.setPaid(false);
            eventRepository.save(e5);

            Event e6 = new Event("Cloud Computing Bootcamp",
                "Intensive 2-day bootcamp on AWS, Azure, and GCP. Get certified-ready with hands-on labs.",
                "Technology", "Computer Lab 3",
                LocalDateTime.now().plusDays(2), 40, "Cloud Club");
            e6.setImageUrl("https://images.unsplash.com/photo-1451187580459-43490279c0fa?w=600");
            e6.setRegisteredCount(35);
            e6.setDepartment("Computer Science");
            e6.setEventType("Workshop");
            e6.setPaid(true);
            e6.setPrice(499.00);
            eventRepository.save(e6);
        }
    }
}
