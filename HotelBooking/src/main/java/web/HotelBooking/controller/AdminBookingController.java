package web.HotelBooking.controller;




import web.HotelBooking.DAO.AdminBookingDTO;
import web.HotelBooking.service.AdminBookingService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/bookings")
public class AdminBookingController {

    private final AdminBookingService adminBookingService;

    public AdminBookingController(
            AdminBookingService adminBookingService) {
        this.adminBookingService = adminBookingService;
    }

    // Get all bookings, with optional status and search filters.
    @GetMapping
    public ResponseEntity<List<AdminBookingDTO>> getBookings(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search) {

        List<AdminBookingDTO> bookings =
                adminBookingService.getBookings(status, search);

        return ResponseEntity.ok(bookings);
    }
}
