package web.HotelBooking.controller;





import web.HotelBooking.DAO.AdminPaymentDTO;
import web.HotelBooking.service.AdminPaymentService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/payments")
public class AdminPaymentController {

    private final AdminPaymentService adminPaymentService;

    public AdminPaymentController(
            AdminPaymentService adminPaymentService) {
        this.adminPaymentService = adminPaymentService;
    }

    // Payment summary
    @GetMapping("/summary")
    public ResponseEntity<Map<String, Object>> getSummary() {

        Map<String, Object> summary = new LinkedHashMap<>();

        summary.put("totalReceived",
                adminPaymentService.getTotalReceived());

        summary.put("weeklyRevenue",
                adminPaymentService.getWeeklyRevenue());

        summary.put("monthlyRevenue",
                adminPaymentService.getMonthlyRevenue());

        summary.put("pendingAmount",
                adminPaymentService.getPendingAmount());

        summary.put("pendingCount",
                adminPaymentService.getPendingCount());

        summary.put("weeklyPaymentCount",
                adminPaymentService.getWeeklyPaymentCount());

        summary.put("monthlyPaymentCount",
                adminPaymentService.getMonthlyPaymentCount());

        return ResponseEntity.ok(summary);
    }

    // Payment list
    @GetMapping
    public ResponseEntity<List<AdminPaymentDTO>> getPayments(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search) {

        return ResponseEntity.ok(
                adminPaymentService.getPayments(status, search)
        );
    }

    // Room/cottage performance
    @GetMapping("/performance")
    public ResponseEntity<List<Map<String, Object>>> getPerformance() {

        List<Object[]> results =
                adminPaymentService.getCottagePerformance();

        List<Map<String, Object>> performance = results.stream()
                .map(row -> {
                    Map<String, Object> item = new LinkedHashMap<>();

                    item.put("roomName", row[0]);
                    item.put("weeklyBookings", row[1]);
                    item.put("weeklyRevenue", row[2]);
                    item.put("monthlyBookings", row[3]);
                    item.put("monthlyRevenue", row[4]);

                    return item;
                })
                .toList();

        return ResponseEntity.ok(performance);
    }
}