package web.HotelBooking.service;

import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Utils;

import org.json.JSONObject;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import web.HotelBooking.Entity.GuestDetails;
import web.HotelBooking.Entity.Payment;
import web.HotelBooking.Repository.PaymentRepository;

import jakarta.persistence.EntityManager;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.UUID;

@Service
public class RazorpayService {

    private final RazorpayClient razorpayClient;
    private final String keyId;
    private final String keySecret;

    private final PaymentRepository paymentRepository;
    private final EntityManager entityManager;
    private final PaymentConfirmationService paymentConfirmationService;

    public RazorpayService(
            @Value("${razorpay.key.id}") String keyId,
            @Value("${razorpay.key.secret}") String keySecret,
            PaymentRepository paymentRepository,
            EntityManager entityManager,
            PaymentConfirmationService paymentConfirmationService
    ) throws RazorpayException {

        this.keyId = keyId;
        this.keySecret = keySecret;
        this.paymentRepository = paymentRepository;
        this.entityManager = entityManager;
        this.paymentConfirmationService = paymentConfirmationService;

        this.razorpayClient = new RazorpayClient(keyId, keySecret);
    }

    // ==========================================
    // CREATE RAZORPAY ORDER
    // ==========================================

    @Transactional
    public JSONObject createOrder(Long guestId) throws RazorpayException {

        if (guestId == null || guestId <= 0) {
            throw new IllegalArgumentException("Valid guest ID is required");
        }

        GuestDetails guest = entityManager.find(
                GuestDetails.class,
                guestId
        );

        if (guest == null) {
            throw new IllegalArgumentException(
                    "Guest not found: " + guestId
            );
        }

        if (!guest.isOtpVerified()) {
            throw new IllegalStateException(
                    "Please verify OTP before payment"
            );
        }

        Integer totalAmount = guest.getTotalAmount();

        if (totalAmount == null || totalAmount <= 0) {
            throw new IllegalArgumentException("Invalid booking amount");
        }

        if ("CONFIRMED".equalsIgnoreCase(guest.getBookingStatus())) {
            throw new IllegalStateException(
                    "This booking is already confirmed"
            );
        }

        // Amount is stored in rupees.
        // Razorpay requires paise.
        long amountPaise = Math.multiplyExact(
                totalAmount.longValue(),
                100L
        );

        JSONObject orderRequest = new JSONObject();

        orderRequest.put("amount", amountPaise);
        orderRequest.put("currency", "INR");

        String receipt = "guest_" + guestId + "_"
                + UUID.randomUUID().toString().substring(0, 8);

        orderRequest.put("receipt", receipt);

        // Create Razorpay order
        com.razorpay.Order razorpayOrder =
                razorpayClient.orders.create(orderRequest);

        JSONObject orderJson = new JSONObject(
                razorpayOrder.toString()
        );

        String orderId = orderJson.getString("id");

        // Save payment record in MySQL
        Payment payment = new Payment();

        payment.setGuestId(guestId);
        payment.setRazorpayOrderId(orderId);
        payment.setAmount(BigDecimal.valueOf(totalAmount));
        payment.setCurrency("INR");
        payment.setPaymentStatus("CREATED");

        paymentRepository.saveAndFlush(payment);

        System.out.println("Razorpay order created: " + orderId);

        // Send order details to React
        JSONObject response = new JSONObject();

        response.put("orderId", orderId);
        response.put("keyId", keyId);
        response.put("amount", amountPaise);
        response.put("currency", "INR");

        return response;
    }

    // ==========================================
    // VERIFY RAZORPAY PAYMENT
    // ==========================================

    @Transactional(rollbackFor = Exception.class)
    public JSONObject verifyPayment(
            String orderId,
            String paymentId,
            String signature
    ) throws RazorpayException {

        if (orderId == null || orderId.isBlank()
                || paymentId == null || paymentId.isBlank()
                || signature == null || signature.isBlank()) {

            throw new IllegalArgumentException(
                    "Payment verification details are required"
            );
        }

        // Step 1: Verify Razorpay signature
        JSONObject attributes = new JSONObject();

        attributes.put("razorpay_order_id", orderId);
        attributes.put("razorpay_payment_id", paymentId);
        attributes.put("razorpay_signature", signature);

        boolean signatureValid = Utils.verifyPaymentSignature(
                attributes,
                keySecret
        );

        if (!signatureValid) {
            throw new IllegalArgumentException(
                    "Invalid Razorpay payment signature"
            );
        }

        // Step 2: Fetch payment directly from Razorpay
        com.razorpay.Payment razorpayPayment =
                razorpayClient.payments.fetch(paymentId);

        JSONObject paymentJson = new JSONObject(
                razorpayPayment.toString()
        );

        String actualOrderId = paymentJson.getString("order_id");
        String paymentStatus = paymentJson.getString("status");
        String currency = paymentJson.getString("currency");

        long capturedAmountPaise = paymentJson.getLong("amount");

        String paymentMethod = paymentJson.optString(
                "method",
                "unknown"
        );

        // Step 3: Validate order ID
        if (!orderId.equals(actualOrderId)) {
            throw new IllegalArgumentException(
                    "Razorpay order ID mismatch"
            );
        }

        // Step 4: Only captured payments can continue
        if (!"captured".equalsIgnoreCase(paymentStatus)) {
            throw new IllegalStateException(
                    "Payment is not captured. Status: " + paymentStatus
            );
        }

        // Step 5: Validate currency
        if (!"INR".equalsIgnoreCase(currency)) {
            throw new IllegalArgumentException(
                    "Invalid payment currency"
            );
        }

        // Step 6: Find the payment order saved in our database
        Object[] paymentRecord = findPaymentRecord(orderId);

        Long guestId = ((Number) paymentRecord[0]).longValue();

        BigDecimal expectedAmount = toBigDecimal(paymentRecord[1]);

        String existingBookingId = paymentRecord[2] == null
                ? null
                : paymentRecord[2].toString();

        // Step 7: Validate actual amount against saved order amount
        long expectedAmountPaise;

        try {
            expectedAmountPaise = expectedAmount
                    .movePointRight(2)
                    .longValueExact();
        } catch (ArithmeticException ex) {
            throw new IllegalStateException(
                    "Invalid amount stored for this payment order"
            );
        }

        if (expectedAmountPaise != capturedAmountPaise) {
            throw new IllegalArgumentException(
                    "Payment amount does not match the booking amount"
            );
        }

        // Step 8: Find guest
        GuestDetails guest = entityManager.find(
                GuestDetails.class,
                guestId
        );

        if (guest == null) {
            throw new IllegalArgumentException(
                    "Guest not found for this payment"
            );
        }

        if (!guest.isOtpVerified()) {
            throw new IllegalStateException(
                    "Guest OTP verification is incomplete"
            );
        }

        if (guest.getTotalAmount() == null
                || guest.getTotalAmount().longValue() * 100L
                != capturedAmountPaise) {

            throw new IllegalArgumentException(
                    "Captured amount does not match guest booking amount"
            );
        }

        System.out.println(
                "Razorpay payment verified successfully: " + paymentId
        );

        // Step 9: Run your existing payment confirmation service.
        // This preserves its existing booking/payment processing.
        JSONObject response = paymentConfirmationService.confirm(
                orderId,
                paymentId,
                paymentMethod,
                capturedAmountPaise
        );

        if (response == null) {
            response = new JSONObject();
        }

        // Step 10: Re-read the payment row.
        // The existing confirmation service may have generated a booking ID.
        Object[] updatedPaymentRecord = findPaymentRecord(orderId);

        String bookingId = updatedPaymentRecord[2] == null
                ? existingBookingId
                : updatedPaymentRecord[2].toString();

        // Keep the booking ID stable when verification is retried.
        if (bookingId == null || bookingId.isBlank()) {
            bookingId = "KOD-" +
                    UUID.randomUUID()
                            .toString()
                            .substring(0, 8)
                            .toUpperCase();
        }

        // Step 11: Check the booking dates and room availability.
        boolean roomAvailable = isRoomAvailable(guest);

        String finalBookingStatus = roomAvailable
                ? "CONFIRMED"
                : "PAYMENT_REVIEW";

        // Step 12: Update payment record in database.
        int paymentRowsUpdated = entityManager.createQuery("""
                UPDATE Payment p
                SET p.paymentStatus = :paymentStatus,
                    p.bookingId = :bookingId
                WHERE p.razorpayOrderId = :orderId
                """)
                .setParameter("paymentStatus", "CAPTURED")
                .setParameter("bookingId", bookingId)
                .setParameter("orderId", orderId)
                .executeUpdate();

        if (paymentRowsUpdated != 1) {
            throw new IllegalStateException(
                    "Unable to update the payment record"
            );
        }

        // Step 13: Update GuestDetails booking status.
        guest.setBookingStatus(finalBookingStatus);

        entityManager.merge(guest);
        entityManager.flush();

        System.out.println(
                "Guest booking status updated: "
                        + guestId + " -> " + finalBookingStatus
        );

        // Step 14: Return complete response to React.
        String guestName = (
                (guest.getFirstName() == null ? "" : guest.getFirstName())
                        + " "
                        + (guest.getLastName() == null ? "" : guest.getLastName())
        ).trim();

        response.put("verified", true);
        response.put("status", "captured");
        response.put("bookingStatus", finalBookingStatus);

        response.put("bookingId", bookingId);
        response.put("guestId", guestId);
        response.put("guestName", guestName);

        response.put("paymentId", paymentId);
        response.put("orderId", orderId);
        response.put("method", paymentMethod);

        response.put("amount", capturedAmountPaise);
        response.put(
                "amountRupees",
                BigDecimal.valueOf(capturedAmountPaise, 2)
        );

        response.put("currency", currency);

        long createdAt = paymentJson.optLong("created_at", 0L);

        response.put(
                "paymentDate",
                createdAt > 0
                        ? Instant.ofEpochSecond(createdAt).toString()
                        : Instant.now().toString()
        );

        response.put(
                "message",
                roomAvailable
                        ? "Payment captured and reservation confirmed"
                        : "Payment captured. Reservation requires manual review"
        );

        return response;
    }

    // ==========================================
    // FIND PAYMENT USING RAZORPAY ORDER ID
    // ==========================================

    private Object[] findPaymentRecord(String orderId) {

        List<Object[]> records = entityManager.createQuery("""
                SELECT p.guestId, p.amount, p.bookingId
                FROM Payment p
                WHERE p.razorpayOrderId = :orderId
                """, Object[].class)
                .setParameter("orderId", orderId)
                .setMaxResults(1)
                .getResultList();

        if (records.isEmpty()) {
            throw new IllegalArgumentException(
                    "Payment order not found in database: " + orderId
            );
        }

        return records.get(0);
    }

    // ==========================================
    // CONVERT PAYMENT AMOUNT TO BIGDECIMAL
    // ==========================================

    private BigDecimal toBigDecimal(Object value) {

        if (value == null) {
            throw new IllegalStateException(
                    "Payment amount is missing in database"
            );
        }

        if (value instanceof BigDecimal amount) {
            return amount;
        }

        return new BigDecimal(value.toString());
    }

    // ==========================================
    // CHECK ROOM AVAILABILITY
    // ==========================================

    private boolean isRoomAvailable(GuestDetails guest) {

        if (guest.getRoomId() == null
                || guest.getCheckIN() == null
                || guest.getCheckOut() == null) {

            return false;
        }

        // This comparison expects dates in yyyy-MM-dd format.
        try {
            LocalDate checkIn = LocalDate.parse(guest.getCheckIN());
            LocalDate checkOut = LocalDate.parse(guest.getCheckOut());

            if (!checkOut.isAfter(checkIn)) {
                return false;
            }
        } catch (DateTimeParseException ex) {
            return false;
        }

        Long conflictingBookings = entityManager.createQuery("""
                SELECT COUNT(g)
                FROM GuestDetails g
                WHERE g.roomId = :roomId
                  AND g.id <> :guestId
                  AND UPPER(g.bookingStatus) IN ('CONFIRMED', 'BOOKED')
                  AND g.checkIN < :checkOut
                  AND g.checkOut > :checkIn
                """, Long.class)
                .setParameter("roomId", guest.getRoomId())
                .setParameter("guestId", guest.getId())
                .setParameter("checkIn", guest.getCheckIN())
                .setParameter("checkOut", guest.getCheckOut())
                .getSingleResult();

        return conflictingBookings == 0;
    }

    // ==========================================
    // RETURN RAZORPAY PUBLIC KEY
    // ==========================================

    public String getKeyId() {
        return keyId;
    }
}