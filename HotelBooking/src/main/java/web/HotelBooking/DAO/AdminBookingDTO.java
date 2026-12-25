package web.HotelBooking.DAO;












public class AdminBookingDTO {

    private Long id;
    private String bookingId;
    private String name;
    private String email;
    private String cottage;
    private String from;
    private String to;
    private Integer nights;
    private Integer guests;
    private Integer total;
    private String status;
    private String paymentStatus;

    public AdminBookingDTO(
            Long id,
            String bookingId,
            String firstName,
            String lastName,
            String email,
            String cottage,
            String from,
            String to,
            Integer nights,
            Integer guests,
            Integer total,
            String status,
            String paymentStatus) {

        this.id = id;
        this.bookingId = bookingId;

        this.name = (
                (firstName == null ? "" : firstName)
                        + " "
                        + (lastName == null ? "" : lastName)
        ).trim();

        this.email = email;
        this.cottage = cottage;
        this.from = from;
        this.to = to;
        this.nights = nights;
        this.guests = guests;
        this.total = total;
        this.status = status;
        this.paymentStatus = paymentStatus;
    }

    public Long getId() { return id; }
    public String getBookingId() { return bookingId; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getCottage() { return cottage; }
    public String getFrom() { return from; }
    public String getTo() { return to; }
    public Integer getNights() { return nights; }
    public Integer getGuests() { return guests; }
    public Integer getTotal() { return total; }
    public String getStatus() { return status; }
    public String getPaymentStatus() { return paymentStatus; }
}
