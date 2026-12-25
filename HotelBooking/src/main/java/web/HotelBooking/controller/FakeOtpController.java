
package web.HotelBooking.controller;

import web.HotelBooking.service.FakeOtpService;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController

@RequestMapping("/api/dev/otp")
public class FakeOtpController {

    private final FakeOtpService fakeOtpService;

    public FakeOtpController(FakeOtpService fakeOtpService) {
        this.fakeOtpService = fakeOtpService;
    }

    public record VerifyOtpRequest(
            Long guestId,
            String otp
    ) {}

    @PostMapping("/verify")
    public ResponseEntity<?> verifyOtp(
            @RequestBody VerifyOtpRequest request) {

        boolean verified = fakeOtpService.verifyOtp(
                request.guestId(),
                request.otp()
        );

        if (!verified) {
            return ResponseEntity.badRequest().body(
                    Map.of(
                            "verified", false,
                            "message", "Invalid OTP or booking state"
                    )
            );
        }

        return ResponseEntity.ok(
                Map.of(
                        "verified", true,
                        "guestId", request.guestId(),
                        "bookingStatus", "PENDING_PAYMENT",
                        "message", "OTP verified successfully"
                )
        );
    }
}
