
package web.HotelBooking.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Service
public class WhatsAppService {

    private final RestClient restClient;
    private final String phoneNumberId;

    public WhatsAppService(
            @Value("${whatsapp.access-token}") String token,
            @Value("${whatsapp.phone-number-id}") String phoneNumberId,
            @Value("${whatsapp.graph-version}") String graphVersion) {

        this.phoneNumberId = phoneNumberId;

        this.restClient = RestClient.builder()
                .baseUrl(
                        "https://graph.facebook.com/" + graphVersion
                )
                .defaultHeader(
                        "Authorization", "Bearer " + token
                )
                .build();
    }

    // Test with Meta's approved hello_world template.
    // No prior 24-hour conversation is required for
    // this template, but the recipient must be allowed.
    public String sendTestMessage(String mobile) {

        Map<String, Object> body = Map.of(
                "messaging_product", "whatsapp",
                "to", mobile,
                "type", "template",
                "template", Map.of(
                        "name", "hello_world",
                        "language", Map.of("code", "en_US")
                )
        );

        return send(body);
    }

    // Ordinary text message.
    // Only works within an eligible 24-hour
    // customer service conversation window.
    public String sendTextMessage(String mobile) {

        Map<String, Object> body = Map.of(
                "messaging_product", "whatsapp",
                "to", mobile,
                "type", "text",
                "text", Map.of(
                        "body",
                        "Welcome to our hotel booking service!"
                )
        );

        return send(body);
    }

    private String send(Map<String, Object> body) {

        return restClient.post()
                .uri("/" + phoneNumberId + "/messages")
                .body(body)
                .retrieve()
                .body(String.class);
    }
}
