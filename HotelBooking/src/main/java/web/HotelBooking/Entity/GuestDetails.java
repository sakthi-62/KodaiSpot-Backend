
package web.HotelBooking.Entity;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonProperty;

@Entity
@Table(name = "guest_details")
public class GuestDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Integer roomId;
    private String roomName;
    private String firstName;
    private String lastName;
    private String email;
    private String phoneNumber;
    private String specialRequest;

    @JsonProperty("checkIn")
    @Column(name = "checkIN")
    private String checkIN;

    private String checkOut;
    private Integer numOfGuest;
    private Integer totalNight;
    private Integer totalAmount;

    @Column(name = "otpVerified", nullable = false)
    private boolean otpVerified = false;

    @Column(name = "bookingStatus", nullable = false)
    private String bookingStatus = "PENDING_OTP";

    public GuestDetails() {
    }

    // ID
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    // Room ID
    public Integer getRoomId() {
        return roomId;
    }

    public void setRoomId(Integer roomId) {
        this.roomId = roomId;
    }

    // Room Name
    public String getRoomName() {
        return roomName;
    }

    public void setRoomName(String roomName) {
        this.roomName = roomName;
    }

    // First Name
    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    // Last Name
    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    // Email
    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    // Phone Number
    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    // Special Request
    public String getSpecialRequest() {
        return specialRequest;
    }

    public void setSpecialRequest(String specialRequest) {
        this.specialRequest = specialRequest;
    }

    // Check In
    public String getCheckIN() {
        return checkIN;
    }

    public void setCheckIN(String checkIN) {
        this.checkIN = checkIN;
    }

    // Check Out
    public String getCheckOut() {
        return checkOut;
    }

    public void setCheckOut(String checkOut) {
        this.checkOut = checkOut;
    }

    // Number of Guests
    public Integer getNumOfGuest() {
        return numOfGuest;
    }

    public void setNumOfGuest(Integer numOfGuest) {
        this.numOfGuest = numOfGuest;
    }

    // Total Nights
    public Integer getTotalNight() {
        return totalNight;
    }

    public void setTotalNight(Integer totalNight) {
        this.totalNight = totalNight;
    }

    // Total Amount
    public Integer getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(Integer totalAmount) {
        this.totalAmount = totalAmount;
    }

    // OTP Verification
    public boolean isOtpVerified() {
        return otpVerified;
    }

    public void setOtpVerified(boolean otpVerified) {
        this.otpVerified = otpVerified;
    }

    // Booking Status
    public String getBookingStatus() {
        return bookingStatus;
    }

    public void setBookingStatus(String bookingStatus) {
        this.bookingStatus = bookingStatus;
    }
}
