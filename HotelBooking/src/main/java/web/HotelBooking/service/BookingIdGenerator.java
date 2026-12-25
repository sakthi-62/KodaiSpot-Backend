
package web.HotelBooking.service;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Component
public class BookingIdGenerator {

    private static final long START_NUMBER = 8891L;

    private static final String LETTERS =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZ";

    private final SecureRandom random = new SecureRandom();

    public String generate(Long paymentDatabaseId) {

        if (paymentDatabaseId == null ||
                paymentDatabaseId <= 0) {

            throw new IllegalArgumentException(
                    "Valid payment database ID is required"
            );
        }

        long bookingNumber = Math.addExact(
                START_NUMBER,
                paymentDatabaseId
        );

        String prefix = generateLetters(3);
        String suffix = generateLetters(2);

        return String.format(
                "%s-%04d-%s",
                prefix,
                bookingNumber,
                suffix
        );
    }

    private String generateLetters(int length) {

        StringBuilder result = new StringBuilder();

        for (int i = 0; i < length; i++) {

            int index = random.nextInt(
                    LETTERS.length()
            );

            result.append(
                    LETTERS.charAt(index)
            );
        }

        return result.toString();
    }
}
