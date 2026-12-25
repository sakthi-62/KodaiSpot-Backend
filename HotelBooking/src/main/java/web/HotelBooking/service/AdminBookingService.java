package web.HotelBooking.service;




import web.HotelBooking.JPA.GuestDetailsRepository;
import web.HotelBooking.DAO.AdminBookingDTO;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AdminBookingService {

    private final GuestDetailsRepository guestDetailsRepository;

    public AdminBookingService(
            GuestDetailsRepository guestDetailsRepository) {
        this.guestDetailsRepository = guestDetailsRepository;
    }

    public List<AdminBookingDTO> getBookings(
            String status,
            String search) {

        // Convert "All Statuses" or empty values to null.
        if (status == null || status.isBlank()
                || status.equalsIgnoreCase("All Statuses")) {
            status = null;
        }

        if (search == null || search.isBlank()) {
            search = null;
        } else {
            search = search.trim();
        }

        return guestDetailsRepository.findAdminBookings(
                status,
                search
        );
    }
}
