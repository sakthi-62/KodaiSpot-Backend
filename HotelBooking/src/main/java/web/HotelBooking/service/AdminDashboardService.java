
package web.HotelBooking.service;

import web.HotelBooking.JPA.GuestDetailsRepository;
import web.HotelBooking.Repository.PaymentRepository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class AdminDashboardService {

    private final GuestDetailsRepository guestDetailsRepository;
    private final PaymentRepository paymentRepository;
    private final JdbcTemplate jdbcTemplate;

    public AdminDashboardService(
            GuestDetailsRepository guestDetailsRepository,
            PaymentRepository paymentRepository,
            JdbcTemplate jdbcTemplate) {

        this.guestDetailsRepository = guestDetailsRepository;
        this.paymentRepository = paymentRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    public Map<String, Object> getOverview() {

        // Total bookings
        long totalBookings = guestDetailsRepository.count();

        // Confirmed bookings
        long confirmedBookings =
                guestDetailsRepository.countByBookingStatusIgnoreCase(
                        "CONFIRMED"
                );

        // Total revenue
        BigDecimal totalRevenue =
                paymentRepository.getTotalRevenue();

        // Pending payment orders
        long pendingPaymentOrders =
                paymentRepository.getPendingPaymentCount();

        // Pending payment amount
        BigDecimal pendingPayments =
                paymentRepository.getPendingPaymentAmount();

        // Total rooms from MySQL
        Long totalRooms = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM room_entity",
                Long.class
        );

        // Dashboard response
        Map<String, Object> result = new LinkedHashMap<>();

        result.put("totalBookings", totalBookings);
        result.put("confirmedBookings", confirmedBookings);
        result.put("totalRevenue", totalRevenue);
        result.put("totalRooms", totalRooms);
        result.put("pendingPayments", pendingPayments);
        result.put("pendingPaymentOrders", pendingPaymentOrders);

        return result;
    }
}
