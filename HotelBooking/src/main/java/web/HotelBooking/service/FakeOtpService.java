
package web.HotelBooking.service;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service

public class FakeOtpService {

    private static final String TEST_OTP = "123456";

    private final JdbcTemplate jdbcTemplate;

    public FakeOtpService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public boolean verifyOtp(Long guestId, String otp) {

        if (guestId == null || otp == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Guest ID and OTP are required"
            );
        }

        // Fixed OTP is only for local development.
        if (!TEST_OTP.equals(otp)) {
            return false;
        }

        int updated = jdbcTemplate.update(
                """
                UPDATE guest_details
                SET otpVerified = TRUE,
                    bookingStatus = 'PENDING_PAYMENT'
                WHERE id = ?
                  AND bookingStatus = 'PENDING_OTP'
                  AND otpVerified = FALSE
                """,
                guestId
        );

        return updated == 1;
    }
}
