package com.campus.event.controller;

import com.campus.event.entity.Event;
import com.campus.event.entity.Payment;
import com.campus.event.entity.Registration;
import com.campus.event.entity.User;
import com.campus.event.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.Map;

@Controller
@RequestMapping("/payment")
public class PaymentController {

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private EventService eventService;

    @Autowired
    private UserService userService;

    @Autowired
    private RegistrationService registrationService;

    private User getCurrentUser(Authentication authentication) {
        return userService.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    /**
     * Show payment page for a paid event.
     */
    @GetMapping("/checkout/{eventId}")
    public String showCheckout(@PathVariable Long eventId,
                                Authentication authentication,
                                Model model) {
        User user = getCurrentUser(authentication);
        Event event = eventService.getEventById(eventId);

        if (!event.isPaid()) {
            return "redirect:/events/" + eventId;
        }

        if (registrationService.isUserRegistered(user, event)) {
            return "redirect:/events/" + eventId;
        }

        model.addAttribute("event", event);
        model.addAttribute("user", user);
        model.addAttribute("razorpayKey", paymentService.getRazorpayKeyId());
        model.addAttribute("amount", (int)(event.getPrice() * 100));

        return "payment/checkout";
    }

    /**
     * Create Razorpay order (called via AJAX).
     */
    @PostMapping("/create-order/{eventId}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> createOrder(@PathVariable Long eventId,
                                                             Authentication authentication) {
        User user = getCurrentUser(authentication);
        Event event = eventService.getEventById(eventId);

        Map<String, Object> response = new HashMap<>();
        try {
            Payment payment = paymentService.createOrder(user, event);
            response.put("orderId", payment.getRazorpayOrderId());
            response.put("amount", (int)(event.getPrice() * 100));
            response.put("currency", "INR");
            response.put("key", paymentService.getRazorpayKeyId());
            response.put("name", event.getName());
            response.put("description", "Registration for " + event.getName());
            response.put("email", user.getEmail());
            response.put("contact", "");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * Verify payment and complete registration.
     */
    @PostMapping("/verify")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> verifyPayment(
            @RequestParam String razorpay_order_id,
            @RequestParam String razorpay_payment_id,
            @RequestParam String razorpay_signature,
            @RequestParam Long eventId,
            Authentication authentication) {

        User user = getCurrentUser(authentication);
        Event event = eventService.getEventById(eventId);
        Map<String, Object> response = new HashMap<>();

        try {
            Payment payment = paymentService.verifyPayment(razorpay_order_id, razorpay_payment_id, razorpay_signature);

            if (payment.getStatus() == Payment.PaymentStatus.SUCCESS) {
                // Complete registration
                registrationService.registerForPaidEvent(user, event, razorpay_payment_id);
                response.put("success", true);
                response.put("message", "Payment successful! You are now registered.");
                response.put("redirectUrl", "/events/" + eventId);
            } else {
                response.put("success", false);
                response.put("message", "Payment verification failed.");
            }
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Payment failed: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * Handle payment failure.
     */
    @PostMapping("/failure")
    public String paymentFailure(@RequestParam Long eventId,
                                  @RequestParam(required = false) String razorpay_order_id,
                                  RedirectAttributes redirectAttributes) {
        if (razorpay_order_id != null) {
            paymentService.markPaymentFailed(razorpay_order_id);
        }
        redirectAttributes.addFlashAttribute("error", "Payment failed. Please try again.");
        return "redirect:/events/" + eventId;
    }
}
