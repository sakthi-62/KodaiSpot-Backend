package web.HotelBooking.Entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "payments",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_payment_booking_id",
                        columnNames = "booking_id"
                ),
                @UniqueConstraint(
                        name = "uk_payment_order_id",
                        columnNames = "razorpay_order_id"
                ),
                @UniqueConstraint(
                        name = "uk_payment_payment_id",
                        columnNames = "razorpay_payment_id"
                )
        }
)
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Link to guest_details.id
    @Column(name = "guest_id", nullable = false)
    private Long guestId;

    // Example: BKG-8892-MM
    @Column(
            name = "booking_id",
            unique = true,
            length = 30
    )
    private String bookingId;

    @Column(
            name = "razorpay_order_id",
            nullable = false,
            unique = true,
            length = 100
    )
    private String razorpayOrderId;

    @Column(
            name = "razorpay_payment_id",
            unique = true,
            length = 100
    )
    private String razorpayPaymentId;

    @Column(
            name = "payment_method",
            length = 50
    )
    private String paymentMethod;

    @Column(
            name = "payment_status",
            nullable = false,
            length = 30
    )
    private String paymentStatus = "CREATED";

    /*
     * Store amount in RUPEES in MySQL.
     *
     * Example:
     * Razorpay = 350000 paise
     * MySQL    = 3500.00 rupees
     */
    @Column(
            name = "amount",
            nullable = false,
            precision = 10,
            scale = 2
    )
    private BigDecimal amount;

    @Column(
            name = "currency",
            nullable = false,
            length = 3
    )
    private String currency = "INR";

    @Column(
            name = "razorpay_fee",
            precision = 10,
            scale = 2
    )
    private BigDecimal razorpayFee;

    @Column(
            name = "razorpay_fee_gst",
            precision = 10,
            scale = 2
    )
    private BigDecimal razorpayFeeGst;

    @Column(name = "payment_date")
    private LocalDateTime paymentDate;

    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private LocalDateTime createdAt;

    public Payment() {
    }

    @PrePersist
    public void onCreate() {

        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }

        if (paymentStatus == null) {
            paymentStatus = "CREATED";
        }

        if (currency == null) {
            currency = "INR";
        }
    }

    // ==============================
    // ID
    // ==============================

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    // ==============================
    // Guest ID
    // ==============================

    public Long getGuestId() {
        return guestId;
    }

    public void setGuestId(Long guestId) {
        this.guestId = guestId;
    }

    // ==============================
    // Booking ID
    // ==============================

    public String getBookingId() {
        return bookingId;
    }

    public void setBookingId(String bookingId) {
        this.bookingId = bookingId;
    }

    // ==============================
    // Razorpay Order ID
    // ==============================

    public String getRazorpayOrderId() {
        return razorpayOrderId;
    }

    public void setRazorpayOrderId(
            String razorpayOrderId
    ) {
        this.razorpayOrderId = razorpayOrderId;
    }

    // ==============================
    // Razorpay Payment ID
    // ==============================

    public String getRazorpayPaymentId() {
        return razorpayPaymentId;
    }

    public void setRazorpayPaymentId(
            String razorpayPaymentId
    ) {
        this.razorpayPaymentId = razorpayPaymentId;
    }

    // ==============================
    // Payment Method
    // ==============================

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(
            String paymentMethod
    ) {
        this.paymentMethod = paymentMethod;
    }

    // ==============================
    // Payment Status
    // ==============================

    public String getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(
            String paymentStatus
    ) {
        this.paymentStatus = paymentStatus;
    }

    // ==============================
    // Amount
    // ==============================

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(
            BigDecimal amount
    ) {
        this.amount = amount;
    }

    // ==============================
    // Currency
    // ==============================

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(
            String currency
    ) {
        this.currency = currency;
    }

    // ==============================
    // Razorpay Fee
    // ==============================

    public BigDecimal getRazorpayFee() {
        return razorpayFee;
    }

    public void setRazorpayFee(
            BigDecimal razorpayFee
    ) {
        this.razorpayFee = razorpayFee;
    }

    // ==============================
    // Razorpay Fee GST
    // ==============================

    public BigDecimal getRazorpayFeeGst() {
        return razorpayFeeGst;
    }

    public void setRazorpayFeeGst(
            BigDecimal razorpayFeeGst
    ) {
        this.razorpayFeeGst = razorpayFeeGst;
    }

    // ==============================
    // Payment Date
    // ==============================

    public LocalDateTime getPaymentDate() {
        return paymentDate;
    }

    public void setPaymentDate(
            LocalDateTime paymentDate
    ) {
        this.paymentDate = paymentDate;
    }

    // ==============================
    // Created At
    // ==============================

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(
            LocalDateTime createdAt
    ) {
        this.createdAt = createdAt;
    }
}