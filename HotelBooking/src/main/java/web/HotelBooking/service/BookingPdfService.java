
package web.HotelBooking.service;

import jakarta.persistence.EntityManager;
import web.HotelBooking.Entity.GuestDetails;

import org.openpdf.text.*;
import org.openpdf.text.pdf.*;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.awt.Color;

@Service
public class BookingPdfService {

    private final EntityManager entityManager;

    public BookingPdfService(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    // ==========================================
    // DOWNLOAD BOOKING CONFIRMATION
    // ==========================================

    @Transactional(readOnly = true)
    public byte[] generateConfirmationPdf(String bookingId) {

        BookingPdfData data = getBookingData(bookingId);

        return generatePdf(data, false);
    }

    // ==========================================
    // DOWNLOAD PAYMENT RECEIPT
    // ==========================================

    @Transactional(readOnly = true)
    public byte[] generateReceiptPdf(String bookingId) {

        BookingPdfData data = getBookingData(bookingId);

        return generatePdf(data, true);
    }

    // ==========================================
    // FETCH BOOKING AND PAYMENT DETAILS
    // ==========================================

    private BookingPdfData getBookingData(String bookingId) {

        if (bookingId == null || bookingId.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Booking ID is required"
            );
        }

        List<Object[]> records = entityManager.createQuery("""
                SELECT
                    p.guestId,
                    p.amount,
                    p.currency,
                    p.paymentStatus,
                    p.razorpayOrderId,
                    p.bookingId
                FROM Payment p
                WHERE p.bookingId = :bookingId
                """, Object[].class)
                .setParameter("bookingId", bookingId)
                .setMaxResults(1)
                .getResultList();

        if (records.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Booking not found: " + bookingId
            );
        }

        Object[] row = records.get(0);

        if (row[0] == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Guest reference not found"
            );
        }

        Long guestId = ((Number) row[0]).longValue();

        BigDecimal amount = row[1] instanceof BigDecimal
                ? (BigDecimal) row[1]
                : new BigDecimal(row[1].toString());

        String currency = row[2] == null
                ? "INR"
                : row[2].toString();

        String paymentStatus = row[3] == null
                ? ""
                : row[3].toString();

        String razorpayOrderId = row[4] == null
                ? ""
                : row[4].toString();

        GuestDetails guest = entityManager.find(
                GuestDetails.class,
                guestId
        );

        if (guest == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Guest details not found"
            );
        }

        // Only issue official PDFs for paid bookings.
        if (!"CAPTURED".equalsIgnoreCase(paymentStatus)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Payment is not captured"
            );
        }

        String bookingStatus = guest.getBookingStatus();

        if (!"CONFIRMED".equalsIgnoreCase(bookingStatus)
                && !"BOOKED".equalsIgnoreCase(bookingStatus)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Reservation is not confirmed yet"
            );
        }

        return new BookingPdfData(
                bookingId,
                guest,
                amount,
                currency,
                paymentStatus,
                razorpayOrderId
        );
    }

    // ==========================================
    // GENERATE PDF
    // ==========================================

    private byte[] generatePdf(
            BookingPdfData data,
            boolean receipt
    ) {

        // FIX: No try-with-resources needed for ByteArrayOutputStream.
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

        try {

            Document document = new Document(
                    PageSize.A4,
                    45, 45, 45, 45
            );

            PdfWriter.getInstance(document, outputStream);

            document.open();

            // Fonts
            Font titleFont = FontFactory.getFont(
                    FontFactory.HELVETICA_BOLD,
                    22,
                    Color.DARK_GRAY
            );

            Font subtitleFont = FontFactory.getFont(
                    FontFactory.HELVETICA,
                    11,
                    Color.GRAY
            );

            Font sectionFont = FontFactory.getFont(
                    FontFactory.HELVETICA_BOLD,
                    13,
                    Color.DARK_GRAY
            );

            // Header
            Paragraph company = new Paragraph(
                    "MISTY MOUNTAINS",
                    titleFont
            );

            company.setAlignment(Element.ALIGN_CENTER);
            document.add(company);

            Paragraph location = new Paragraph(
                    "Kodaikanal, Tamil Nadu",
                    subtitleFont
            );

            location.setAlignment(Element.ALIGN_CENTER);
            document.add(location);

            document.add(new Paragraph(" "));

            // Document title
            String heading = receipt
                    ? "PAYMENT RECEIPT"
                    : "BOOKING CONFIRMATION";

            Paragraph title = new Paragraph(
                    heading,
                    sectionFont
            );

            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);

            Paragraph generatedDate = new Paragraph(
                    "Generated on: " +
                            LocalDateTime.now().format(
                                    DateTimeFormatter.ofPattern(
                                            "dd MMM yyyy, hh:mm a"
                                    )
                            ),
                    subtitleFont
            );

            generatedDate.setAlignment(Element.ALIGN_CENTER);
            document.add(generatedDate);

            document.add(new Paragraph(" "));
            document.add(new Paragraph(" "));

            // Booking information
            Paragraph bookingHeading = new Paragraph(
                    "BOOKING DETAILS",
                    sectionFont
            );

            document.add(bookingHeading);
            document.add(new Paragraph(" "));

            PdfPTable table = new PdfPTable(2);

            table.setWidthPercentage(100);
            table.setWidths(new float[]{35, 65});

            addRow(table, "Booking ID", data.bookingId);

            addRow(
                    table,
                    "Guest Name",
                    safe(data.guest.getFirstName()) + " "
                            + safe(data.guest.getLastName())
            );

            addRow(
                    table,
                    "Email",
                    data.guest.getEmail()
            );

            addRow(
                    table,
                    "Phone Number",
                    data.guest.getPhoneNumber()
            );

            addRow(
                    table,
                    "Room Name",
                    data.guest.getRoomName()
            );

            addRow(
                    table,
                    "Check-in",
                    formatDate(data.guest.getCheckIN())
            );

            addRow(
                    table,
                    "Check-out",
                    formatDate(data.guest.getCheckOut())
            );

            addRow(
                    table,
                    "Number of Guests",
                    String.valueOf(data.guest.getNumOfGuest())
            );

            addRow(
                    table,
                    "Number of Nights",
                    String.valueOf(data.guest.getTotalNight())
            );

            document.add(table);

            document.add(new Paragraph(" "));
            document.add(new Paragraph(" "));

            // Payment information
            Paragraph paymentHeading = new Paragraph(
                    "PAYMENT DETAILS",
                    sectionFont
            );

            document.add(paymentHeading);
            document.add(new Paragraph(" "));

            PdfPTable paymentTable = new PdfPTable(2);

            paymentTable.setWidthPercentage(100);
            paymentTable.setWidths(new float[]{35, 65});

            addRow(
                    paymentTable,
                    "Booking ID",
                    data.bookingId
            );

            addRow(
                    paymentTable,
                    "Razorpay Order ID",
                    data.razorpayOrderId
            );

            addRow(
                    paymentTable,
                    "Payment Status",
                    data.paymentStatus
            );

            addRow(
                    paymentTable,
                    "Currency",
                    data.currency
            );

            addRow(
                    paymentTable,
                    "Amount Paid",
                    formatAmount(data.amount)
            );

            document.add(paymentTable);

            document.add(new Paragraph(" "));
            document.add(new Paragraph(" "));

            // Final status message
            Font successFont = FontFactory.getFont(
                    FontFactory.HELVETICA_BOLD,
                    12,
                    new Color(32, 100, 60)
            );

            Paragraph status = new Paragraph(
                    receipt
                            ? "PAYMENT RECEIVED SUCCESSFULLY"
                            : "YOUR RESERVATION IS CONFIRMED",
                    successFont
            );

            status.setAlignment(Element.ALIGN_CENTER);
            document.add(status);

            document.add(new Paragraph(" "));
            document.add(new Paragraph(" "));

            // Footer
            Paragraph footer = new Paragraph(
                    "Thank you for choosing Misty Mountains.\n" +
                            "We look forward to welcoming you to Kodaikanal.",
                    subtitleFont
            );

            footer.setAlignment(Element.ALIGN_CENTER);
            document.add(footer);

            // Close PDF document
            document.close();

            // Return generated PDF bytes
            return outputStream.toByteArray();

        } catch (DocumentException e) {

            throw new IllegalStateException(
                    "Unable to generate PDF",
                    e
            );
        }
    }

    // ==========================================
    // ADD TABLE ROW
    // ==========================================

    private void addRow(
            PdfPTable table,
            String label,
            String value
    ) {

        PdfPCell labelCell = new PdfPCell(
                new Phrase(label)
        );

        labelCell.setPadding(9);
        labelCell.setBackgroundColor(new Color(240, 240, 235));

        PdfPCell valueCell = new PdfPCell(
                new Phrase(safe(value))
        );

        valueCell.setPadding(9);

        table.addCell(labelCell);
        table.addCell(valueCell);
    }

    // ==========================================
    // FORMAT AMOUNT
    // ==========================================

    private String formatAmount(BigDecimal amount) {

        DecimalFormat formatter = new DecimalFormat("#,##0.00");

        return "INR " + formatter.format(amount);
    }

    // ==========================================
    // FORMAT DATE
    // ==========================================

    private String formatDate(String value) {

        if (value == null || value.isBlank()) {
            return "Not available";
        }

        try {

            return LocalDate.parse(value).format(
                    DateTimeFormatter.ofPattern("dd MMM yyyy")
            );

        } catch (Exception ignored) {

            return value;
        }
    }

    // ==========================================
    // NULL SAFE STRING
    // ==========================================

    private String safe(String value) {

        return value == null || value.isBlank()
                ? "Not available"
                : value;
    }

    // ==========================================
    // BOOKING PDF DATA RECORD
    // ==========================================

    private record BookingPdfData(
            String bookingId,
            GuestDetails guest,
            BigDecimal amount,
            String currency,
            String paymentStatus,
            String razorpayOrderId
    ) {
    }
}
