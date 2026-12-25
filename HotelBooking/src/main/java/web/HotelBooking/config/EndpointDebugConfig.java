
package web.HotelBooking.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

@Configuration
public class EndpointDebugConfig {

    @Bean
    CommandLineRunner showEndpoints(
            RequestMappingHandlerMapping mappings) {

        return args -> mappings
                .getHandlerMethods()
                .forEach((mapping, method) -> {

                    if (mapping.toString()
                            .contains("whatsapp")) {

                        System.out.println(
                                "REGISTERED ENDPOINT: " + mapping
                        );
                    }
                });
    }
}
