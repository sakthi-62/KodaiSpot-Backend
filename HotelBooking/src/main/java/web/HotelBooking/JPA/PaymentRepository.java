package web.HotelBooking.Repository;




import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

import web.HotelBooking.Entity.Payment;

import java.math.BigDecimal;
import java.util.Optional;

public interface PaymentRepository
        extends JpaRepository<Payment, Long> {

    Optional<Payment> findByBookingId(String bookingId);

    Optional<Payment> findByGuestId(Long guestId);

    Optional<Payment> findByRazorpayOrderId(String razorpayOrderId);

    Optional<Payment> findByRazorpayPaymentId(String razorpayPaymentId);

    boolean existsByBookingId(String bookingId);

    // Existing Razorpay locking query
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT p
        FROM Payment p
        WHERE p.razorpayOrderId = :orderId
    """)
    Optional<Payment> findByOrderIdForUpdate(
            @Param("orderId") String orderId
    );

    // Dashboard: Total successful payment revenue
    @Query("""
        SELECT COALESCE(SUM(p.amount), 0)
        FROM Payment p
        WHERE UPPER(p.paymentStatus) IN ('SUCCESS', 'PAID')
    """)
    BigDecimal getTotalRevenue();

    // Dashboard: Pending payment count
    @Query("""
        SELECT COUNT(p)
        FROM Payment p
        WHERE UPPER(p.paymentStatus) IN ('CREATED', 'PENDING')
    """)
    long getPendingPaymentCount();

    // Dashboard: Pending payment amount
    @Query("""
        SELECT COALESCE(SUM(p.amount), 0)
        FROM Payment p
        WHERE UPPER(p.paymentStatus) IN ('CREATED', 'PENDING')
    """)
    BigDecimal getPendingPaymentAmount();
}
