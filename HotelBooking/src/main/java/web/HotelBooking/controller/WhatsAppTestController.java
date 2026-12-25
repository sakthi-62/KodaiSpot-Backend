
package web.HotelBooking.controller;

import web.HotelBooking.service.WhatsAppService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClientResponseException;

import java.util.Map;

@RestController
@RequestMapping("/api/whatsapp")
public class WhatsAppTestController {

    private final WhatsAppService whatsAppService;

    public WhatsAppTestController(
            WhatsAppService whatsAppService) {

        this.whatsAppService = whatsAppService;
    }

    @GetMapping("/check")
    public String check() {
        return "WhatsApp Controller Working";
    }

    @PostMapping("/test")
    public ResponseEntity<?> sendTest(
            @RequestBody Map<String, String> request) {

        String mobile = request.get("mobile");

        if (mobile == null ||
                !mobile.matches("^91[6-9]\\d{9}$")) {

            return ResponseEntity.badRequest().body(
                    Map.of("error", "Invalid mobile number")
            );
        }

        try {
            String result =
                    whatsAppService.sendTestMessage(mobile);

            return ResponseEntity.ok(result);

        } catch (RestClientResponseException e) {

            System.err.println(
                    "Meta API Status: " + e.getStatusCode()
            );

            System.err.println(
                    "Meta API Error: " +
                            e.getResponseBodyAsString()
            );

            return ResponseEntity.status(502).body(
                    Map.of(
                            "error", "Meta WhatsApp API rejected request",
                            "metaStatus", e.getStatusCode().value()
                    )
            );

        } catch (Exception e) {
            e.printStackTrace();

            return ResponseEntity.internalServerError().body(
                    Map.of("error", "Internal WhatsApp service error")
            );
        }
    }
}
