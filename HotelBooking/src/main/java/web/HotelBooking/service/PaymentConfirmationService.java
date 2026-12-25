
package web.HotelBooking.service;

import org.json.JSONObject;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import web.HotelBooking.Entity.Payment;
import web.HotelBooking.Entity.GuestDetails;
import web.HotelBooking.Repository.PaymentRepository;

import jakarta.persistence.EntityManager;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
public class PaymentConfirmationService {

    private final PaymentRepository paymentRepository;
    private final BookingIdGenerator bookingIdGenerator;
    private final EntityManager entityManager;

    public PaymentConfirmationService(
            PaymentRepository paymentRepository,
            BookingIdGenerator bookingIdGenerator,
            EntityManager entityManager
    ) {
        this.paymentRepository = paymentRepository;
        this.bookingIdGenerator = bookingIdGenerator;
        this.entityManager = entityManager;
    }

    @Transactional
    public JSONObject confirm(
            String orderId,
            String paymentId,
            String method,
            long capturedAmountPaise
    ) {

        // Lock payment row to prevent duplicate processing
        Payment payment = paymentRepository
                .findByOrderIdForUpdate(orderId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Payment order not found in database"
                        )
                );

        long expectedAmountPaise =
                payment.getAmount()
                        .movePointRight(2)
                        .longValueExact();

        if (capturedAmountPaise != expectedAmountPaise) {
            throw new IllegalArgumentException(
                    "Payment amount mismatch"
            );
        }

        if (!"INR".equalsIgnoreCase(
                payment.getCurrency()
        )) {
            throw new IllegalArgumentException(
                    "Stored payment currency mismatch"
            );
        }

        if (payment.getRazorpayPaymentId() != null &&
                !payment.getRazorpayPaymentId()
                        .equals(paymentId)) {
            throw new IllegalStateException(
                    "This order already has another payment"
            );
        }

        GuestDetails guest = entityManager.find(
                GuestDetails.class,
                payment.getGuestId()
        );

        if (guest == null) {
            throw new IllegalArgumentException(
                    "Guest record not found"
            );
        }

        if (!guest.isOtpVerified()) {
            throw new IllegalStateException(
                    "Guest OTP is not verified"
            );
        }

        // Before marking the reservation CONFIRMED,
        // you must check room availability with a
        // transaction-safe room lock or reservation system.
        //
        // This implementation records a captured payment,
        // but does not claim that room availability
        // has been secured.

        if (!"CAPTURED".equalsIgnoreCase(
                payment.getPaymentStatus()
        )) {

            payment.setRazorpayPaymentId(paymentId);
            payment.setPaymentMethod(method);
            payment.setPaymentStatus("CAPTURED");
            payment.setPaymentDate(LocalDateTime.now());
        }

        // Generate only once, using the unique database ID
        if (payment.getBookingId() == null) {

            String bookingId =
                    bookingIdGenerator.generate(
                            payment.getId()
                    );

            payment.setBookingId(bookingId);
        }

        paymentRepository.saveAndFlush(payment);

        String guestName =
                (
                        (guest.getFirstName() == null
                                ? ""
                                : guest.getFirstName())
                                + " " +
                                (guest.getLastName() == null
                                        ? ""
                                        : guest.getLastName())
                ).trim();

        JSONObject result = new JSONObject();

        result.put("verified", true);
        result.put("status", "captured");

        result.put(
                "bookingId",
                payment.getBookingId()
        );

        result.put(
                "guestId",
                guest.getId()
        );

        result.put(
                "guestName",
                guestName
        );

        result.put(
                "bookingStatus",
                guest.getBookingStatus()
        );

        result.put(
                "paymentId",
                payment.getRazorpayPaymentId()
        );

        result.put(
                "orderId",
                payment.getRazorpayOrderId()
        );

        result.put(
                "method",
                payment.getPaymentMethod()
        );

        result.put(
                "amountRupees",
                payment.getAmount()
        );

        result.put(
                "amount",
                payment.getAmount()
                        .movePointRight(2)
                        .longValueExact()
        );

        result.put(
                "currency",
                payment.getCurrency()
        );

        result.put(
                "paymentDate",
                payment.getPaymentDate() == null
                        ? ""
                        : payment.getPaymentDate().toString()
        );

        System.out.println(
                "Payment saved. Booking ID: " +
                        payment.getBookingId()
        );

        return result;
    }
}
