
package web.HotelBooking.controller;

import org.json.JSONObject;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import web.HotelBooking.service.RazorpayService;

import java.util.Map;

@RestController
@RequestMapping("/api/payment")
public class PaymentController {

    private final RazorpayService razorpayService;

    public PaymentController(
            RazorpayService razorpayService
    ) {
        this.razorpayService = razorpayService;
    }

    @PostMapping("/create-order")
    public ResponseEntity<?> createOrder(
            @RequestBody Map<String, Object> request
    ) {
        try {

            Object guestIdValue = request.get("guestId");

            if (guestIdValue == null) {
                return ResponseEntity.badRequest()
                        .body(Map.of(
                                "message",
                                "Guest ID is required"
                        ));
            }

            Long guestId = Long.valueOf(
                    guestIdValue.toString()
            );

            JSONObject result =
                    razorpayService.createOrder(guestId);

            return ResponseEntity.ok(
                    result.toMap()
            );

        } catch (Exception e) {

            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "message",
                            e.getMessage() == null
                                    ? "Unable to create payment order"
                                    : e.getMessage()
                    ));
        }
    }

    @PostMapping("/verify")
    public ResponseEntity<?> verify(
            @RequestBody Map<String, String> request
    ) {
        try {

            String orderId =
                    request.get("razorpay_order_id");

            String paymentId =
                    request.get("razorpay_payment_id");

            String signature =
                    request.get("razorpay_signature");

            JSONObject result =
                    razorpayService.verifyPayment(
                            orderId,
                            paymentId,
                            signature
                    );

            return ResponseEntity.ok(
                    result.toMap()
            );

        } catch (Exception e) {

            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "verified",
                            false,
                            "message",
                            e.getMessage() == null
                                    ? "Payment verification failed"
                                    : e.getMessage()
                    ));
        }
    }
}
