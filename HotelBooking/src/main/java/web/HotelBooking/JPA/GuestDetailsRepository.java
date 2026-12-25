
package web.HotelBooking.JPA;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import web.HotelBooking.Entity.GuestDetails;
import web.HotelBooking.Entity.Payment;
import web.HotelBooking.DAO.AdminBookingDTO;

@Repository
public interface GuestDetailsRepository
        extends JpaRepository<GuestDetails, Long> {

    // Count bookings by booking status
    long countByBookingStatusIgnoreCase(String bookingStatus);

    // Get booking details for the admin dashboard
    @Query("""
        SELECT new web.HotelBooking.DAO.AdminBookingDTO(
            g.id,
            p.bookingId,
            g.firstName,
            g.lastName,
            g.email,
            g.roomName,
            g.checkIN,
            g.checkOut,
            g.totalNight,
            g.numOfGuest,
            g.totalAmount,
            g.bookingStatus,
            p.paymentStatus
        )
        FROM GuestDetails g
        LEFT JOIN Payment p ON p.guestId = g.id
        WHERE
            (:status IS NULL OR LOWER(g.bookingStatus) = LOWER(:status))
            AND
            (
                :search IS NULL
                OR LOWER(COALESCE(p.bookingId, ''))
                    LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(
                    CONCAT(
                        COALESCE(g.firstName, ''),
                        ' ',
                        COALESCE(g.lastName, '')
                    )
                ) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(COALESCE(g.roomName, ''))
                    LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(COALESCE(g.email, ''))
                    LIKE LOWER(CONCAT('%', :search, '%'))
            )
        ORDER BY g.id DESC
    """)
    List<AdminBookingDTO> findAdminBookings(
            @Param("status") String status,
            @Param("search") String search
    );
}
