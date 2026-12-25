package web.HotelBooking.DAO;









public record AdminLoginResponse(
        String token,
        String email,
        String role
) {}
