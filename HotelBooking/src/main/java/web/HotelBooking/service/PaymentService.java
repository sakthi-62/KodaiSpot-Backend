
package web.HotelBooking.service;

import com.razorpay.Order;
import com.razorpay.Payment;
import com.razorpay.RazorpayClient;

import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HexFormat;
import java.util.Map;

@Service
public class PaymentService {

    private final RazorpayClient razorpay;
    private final JdbcTemplate jdbc;
    private final String keyId;
    private final String keySecret;

    public PaymentService(
            RazorpayClient razorpay,
            JdbcTemplate jdbc,
            @Value("${razorpay.key.id}") String keyId,
            @Value("${razorpay.key.secret}") String keySecret
    ) {
        this.razorpay = razorpay;
        this.jdbc = jdbc;
        this.keyId = keyId;
        this.keySecret = keySecret;
    }

    public record CreateOrderRequest(Long guestId) {}

    public record VerifyRequest(
            String razorpay_order_id,
            String razorpay_payment_id,
            String razorpay_signature
    ) {}

    public Map<String, Object> createOrder(
            CreateOrderRequest request
    ) throws Exception {

        if (request == null || request.guestId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Guest ID required"
            );
        }

        Long guestId = request.guestId();

        var guests = jdbc.queryForList(
                """
                SELECT id, TotalAmount, otpVerified,
                       bookingStatus
                FROM guest_details
                WHERE id = ?
                """,
                guestId
        );

        if (guests.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Guest not found"
            );
        }

        Map<String, Object> guest = guests.get(0);

        boolean verified = Boolean.TRUE.equals(
                guest.get("otpVerified")
        ) || Integer.valueOf(1).equals(
                guest.get("otpVerified")
        );

        if (!verified) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Complete OTP verification first"
            );
        }

        if (!"PENDING_PAYMENT".equals(
                guest.get("bookingStatus")
        )) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Booking is not ready for payment"
            );
        }

        BigDecimal amount = new BigDecimal(
                guest.get("TotalAmount").toString()
        );

        if (amount.signum() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid amount"
            );
        }

        // Razorpay uses paise.
        long amountPaise = amount
                .movePointRight(2)
                .longValueExact();

        JSONObject options = new JSONObject();
        options.put("amount", amountPaise);
        options.put("currency", "INR");
        options.put("receipt", "guest_" + guestId);
        options.put("payment_capture", 1);

        Order order = razorpay.orders.create(options);

        String orderId = order.get("id");

        jdbc.update(
                """
                INSERT INTO payments
                (guest_id, razorpay_order_id,
                 payment_status, amount, currency)
                VALUES (?, ?, 'CREATED', ?, 'INR')
                """,
                guestId, orderId, amount
        );

        return Map.of(
                "keyId", keyId,
                "orderId", orderId,
                "amount", amountPaise,
                "currency", "INR",
                "guestId", guestId
        );
    }

    private boolean validSignature(
            String orderId,
            String paymentId,
            String receivedSignature
    ) throws Exception {

        if (orderId == null || paymentId == null
                || receivedSignature == null) {
            return false;
        }

        String message = orderId + "|" + paymentId;

        Mac mac = Mac.getInstance("HmacSHA256");

        mac.init(new SecretKeySpec(
                keySecret.getBytes(StandardCharsets.UTF_8),
                "HmacSHA256"
        ));

        String expected = HexFormat.of().formatHex(
                mac.doFinal(
                        message.getBytes(StandardCharsets.UTF_8)
                )
        );

        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.US_ASCII),
                receivedSignature.getBytes(StandardCharsets.US_ASCII)
        );
    }

    @Transactional
    public Map<String, Object> verifyPayment(
            VerifyRequest request
    ) throws Exception {

        if (request == null || !validSignature(
                request.razorpay_order_id(),
                request.razorpay_payment_id(),
                request.razorpay_signature()
        )) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid payment signature"
            );
        }

        // Lock the payment row during verification.
        var rows = jdbc.queryForList(
                """
                SELECT id, guest_id, amount, payment_status
                FROM payments
                WHERE razorpay_order_id = ?
                FOR UPDATE
                """,
                request.razorpay_order_id()
        );

        if (rows.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Payment order not found"
            );
        }

        Map<String, Object> saved = rows.get(0);

        Long paymentRowId =
                ((Number) saved.get("id")).longValue();

        Long guestId =
                ((Number) saved.get("guest_id")).longValue();

        // Fetch payment directly from Razorpay.
        Payment payment = razorpay.payments.fetch(
                request.razorpay_payment_id()
        );

        JSONObject details = payment.toJson();

        String actualOrderId =
                details.getString("order_id");

        String actualStatus =
                details.getString("status");

        String method =
                details.optString("method", "unknown");

        String currency =
                details.getString("currency");

        long paidPaise =
                details.getLong("amount");

        BigDecimal expectedAmount =
                new BigDecimal(saved.get("amount").toString());

        long expectedPaise = expectedAmount
                .movePointRight(2)
                .longValueExact();

        if (!request.razorpay_order_id()
                .equals(actualOrderId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Razorpay order mismatch"
            );
        }

        if (paidPaise != expectedPaise
                || !"INR".equals(currency)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment amount or currency mismatch"
            );
        }

        if (!"captured".equalsIgnoreCase(actualStatus)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Payment is not captured yet"
            );
        }

        // Razorpay created_at is the creation timestamp,
        // not necessarily the capture timestamp.
        long createdAt = details.getLong("created_at");

        LocalDateTime paymentCreatedAt =
                LocalDateTime.ofInstant(
                        Instant.ofEpochSecond(createdAt),
                        ZoneOffset.UTC
                );

        // Save trusted payment details.
        jdbc.update(
                """
                UPDATE payments
                SET razorpay_payment_id = ?,
                    payment_method = ?,
                    payment_status = 'CAPTURED',
                    payment_date = ?
                WHERE id = ?
                  AND (razorpay_payment_id IS NULL
                       OR razorpay_payment_id = ?)
                """,
                request.razorpay_payment_id(),
                method,
                paymentCreatedAt,
                paymentRowId,
                request.razorpay_payment_id()
        );

        // Development-only confirmation transition.
        // Production must first finalize the room hold
        // with concurrency-safe availability checks.
        jdbc.update(
                """
                UPDATE guest_details
                SET bookingStatus = 'CONFIRMED'
                WHERE id = ?
                  AND otpVerified = TRUE
                  AND bookingStatus = 'PENDING_PAYMENT'
                """,
                guestId
        );

        return Map.of(
                "verified", true,
                "guestId", guestId,
                "paymentId", request.razorpay_payment_id(),
                "orderId", actualOrderId,
                "method", method,
                "status", actualStatus,
                "amount", expectedAmount,
                "currency", currency,
                "paymentDate", paymentCreatedAt.toString()
        );
    }
}
