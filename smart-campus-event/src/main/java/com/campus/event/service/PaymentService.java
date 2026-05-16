package com.campus.event.service;

import com.campus.event.entity.Event;
import com.campus.event.entity.Payment;
import com.campus.event.entity.User;
import com.campus.event.repository.PaymentRepository;
import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Utils;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;

@Service
public class PaymentService {

    private static final Logger logger = LoggerFactory.getLogger(PaymentService.class);

    @Value("${razorpay.key.id:rzp_test_dummy}")
    private String razorpayKeyId;

    @Value("${razorpay.key.secret:dummy_secret}")
    private String razorpayKeySecret;

    @Autowired
    private PaymentRepository paymentRepository;

    /**
     * Create a Razorpay order for event payment.
     * Returns the order ID needed by the frontend.
     */
    public Payment createOrder(User user, Event event) {
        try {
            RazorpayClient razorpayClient = new RazorpayClient(razorpayKeyId, razorpayKeySecret);

            JSONObject orderRequest = new JSONObject();
            orderRequest.put("amount", (int)(event.getPrice() * 100)); // Amount in paise
            orderRequest.put("currency", "INR");
            orderRequest.put("receipt", "rcpt_event_" + event.getId() + "_user_" + user.getId());
            orderRequest.put("payment_capture", 1);

            Order order = razorpayClient.orders.create(orderRequest);

            Payment payment = new Payment();
            payment.setRazorpayOrderId(order.get("id"));
            payment.setUser(user);
            payment.setEvent(event);
            payment.setAmount(event.getPrice());
            payment.setCurrency("INR");
            payment.setStatus(Payment.PaymentStatus.CREATED);

            return paymentRepository.save(payment);
        } catch (RazorpayException e) {
            logger.error("Failed to create Razorpay order: {}", e.getMessage());
            throw new RuntimeException("Payment order creation failed: " + e.getMessage());
        }
    }

    /**
     * Verify and confirm payment using Razorpay signature.
     */
    public Payment verifyPayment(String razorpayOrderId, String razorpayPaymentId, String razorpaySignature) {
        Payment payment = paymentRepository.findByRazorpayOrderId(razorpayOrderId)
                .orElseThrow(() -> new RuntimeException("Payment order not found: " + razorpayOrderId));

        try {
            JSONObject attributes = new JSONObject();
            attributes.put("razorpay_order_id", razorpayOrderId);
            attributes.put("razorpay_payment_id", razorpayPaymentId);
            attributes.put("razorpay_signature", razorpaySignature);

            boolean isValid = Utils.verifyPaymentSignature(attributes, razorpayKeySecret);

            if (isValid) {
                payment.setRazorpayPaymentId(razorpayPaymentId);
                payment.setRazorpaySignature(razorpaySignature);
                payment.setStatus(Payment.PaymentStatus.SUCCESS);
                payment.setPaidAt(LocalDateTime.now());
                logger.info("Payment verified successfully: {}", razorpayPaymentId);
            } else {
                payment.setStatus(Payment.PaymentStatus.FAILED);
                logger.warn("Payment verification failed for order: {}", razorpayOrderId);
            }

            return paymentRepository.save(payment);
        } catch (RazorpayException e) {
            payment.setStatus(Payment.PaymentStatus.FAILED);
            paymentRepository.save(payment);
            logger.error("Payment verification error: {}", e.getMessage());
            throw new RuntimeException("Payment verification failed: " + e.getMessage());
        }
    }

    /**
     * Mark payment as failed.
     */
    public void markPaymentFailed(String razorpayOrderId) {
        paymentRepository.findByRazorpayOrderId(razorpayOrderId).ifPresent(payment -> {
            payment.setStatus(Payment.PaymentStatus.FAILED);
            paymentRepository.save(payment);
        });
    }

    public String getRazorpayKeyId() {
        return razorpayKeyId;
    }
}
