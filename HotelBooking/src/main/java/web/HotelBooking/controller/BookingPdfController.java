package web.HotelBooking.controller;

import web.HotelBooking.service.BookingPdfService;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/bookings")
public class BookingPdfController {

    private final BookingPdfService bookingPdfService;

    public BookingPdfController(
            BookingPdfService bookingPdfService
    ) {
        this.bookingPdfService = bookingPdfService;
    }

    // ==========================================
    // BOOKING CONFIRMATION PDF
    // ==========================================

    @GetMapping("/{bookingId}/confirmation-pdf")
    public ResponseEntity<byte[]> downloadConfirmation(
            @PathVariable String bookingId
    ) {

        byte[] pdf =
                bookingPdfService.generateConfirmationPdf(bookingId);

        return pdfResponse(
                pdf,
                "Booking-Confirmation-" + bookingId + ".pdf"
        );
    }

    // ==========================================
    // PAYMENT RECEIPT PDF
    // ==========================================

    @GetMapping("/{bookingId}/receipt-pdf")
    public ResponseEntity<byte[]> downloadReceipt(
            @PathVariable String bookingId
    ) {

        byte[] pdf =
                bookingPdfService.generateReceiptPdf(bookingId);

        return pdfResponse(
                pdf,
                "Payment-Receipt-" + bookingId + ".pdf"
        );
    }

    // ==========================================
    // COMMON PDF RESPONSE
    // ==========================================

    private ResponseEntity<byte[]> pdfResponse(
            byte[] pdf,
            String filename
    ) {

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + filename + "\""
                )
                .header(
                        HttpHeaders.CACHE_CONTROL,
                        "no-store"
                )
                .body(pdf);
    }
}