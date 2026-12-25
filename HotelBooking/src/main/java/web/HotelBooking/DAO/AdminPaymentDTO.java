package web.HotelBooking.DAO;



import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AdminPaymentDTO(
        Long paymentId,
        String bookingId,
        Long guestId,
        String guestName,
        String phoneNumber,
        String roomName,
        BigDecimal amount,
        String currency,
        String paymentMethod,
        String paymentStatus,
        String razorpayPaymentId,
        LocalDateTime paymentDate
) {}