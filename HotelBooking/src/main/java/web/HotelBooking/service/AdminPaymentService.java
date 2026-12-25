package web.HotelBooking.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import web.HotelBooking.DAO.AdminPaymentDTO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.DayOfWeek;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class AdminPaymentService {

    private final EntityManager entityManager;

    public AdminPaymentService(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    private static final String CAPTURED =
            "CAPTURED";

    public BigDecimal getTotalReceived() {
        return sumCaptured(null, null);
    }

    public BigDecimal getWeeklyRevenue() {
        LocalDate today = LocalDate.now();

        LocalDateTime start = today
                .with(DayOfWeek.MONDAY)
                .atStartOfDay();

        LocalDateTime end = start.plusWeeks(1);

        return sumCaptured(start, end);
    }

    public BigDecimal getMonthlyRevenue() {
        LocalDate today = LocalDate.now();

        LocalDateTime start = today
                .withDayOfMonth(1)
                .atStartOfDay();

        LocalDateTime end = start.plusMonths(1);

        return sumCaptured(start, end);
    }

    private BigDecimal sumCaptured(
            LocalDateTime start,
            LocalDateTime end
    ) {
        String jpql = """
            SELECT COALESCE(SUM(p.amount), 0)
            FROM Payment p
            WHERE UPPER(p.paymentStatus) = :status
            """;

        if (start != null) {
            jpql += """
                AND p.paymentDate >= :start
                AND p.paymentDate < :end
                """;
        }

        var query = entityManager.createQuery(
                jpql,
                BigDecimal.class
        );

        query.setParameter("status", CAPTURED);

        if (start != null) {
            query.setParameter("start", start);
            query.setParameter("end", end);
        }

        BigDecimal result = query.getSingleResult();

        return result == null
                ? BigDecimal.ZERO
                : result;
    }

    public long getPendingCount() {
        return entityManager.createQuery("""
            SELECT COUNT(p)
            FROM Payment p
            WHERE UPPER(p.paymentStatus)
                IN ('CREATED', 'PENDING')
            """, Long.class).getSingleResult();
    }

    public BigDecimal getPendingAmount() {
        BigDecimal result = entityManager.createQuery("""
            SELECT COALESCE(SUM(p.amount), 0)
            FROM Payment p
            WHERE UPPER(p.paymentStatus)
                IN ('CREATED', 'PENDING')
            """, BigDecimal.class).getSingleResult();

        return result == null
                ? BigDecimal.ZERO
                : result;
    }

    public List<AdminPaymentDTO> getPayments(
            String status,
            String search
    ) {
        StringBuilder jpql = new StringBuilder("""
            SELECT new web.HotelBooking.DAO.AdminPaymentDTO(
                p.id,
                p.bookingId,
                p.guestId,
                CONCAT(
                    COALESCE(g.firstName, ''),
                    ' ',
                    COALESCE(g.lastName, '')
                ),
                g.phoneNumber,
                g.roomName,
                p.amount,
                p.currency,
                p.paymentMethod,
                p.paymentStatus,
                p.razorpayPaymentId,
                p.paymentDate
            )
            FROM Payment p
            LEFT JOIN GuestDetails g
                ON g.id = p.guestId
            WHERE 1 = 1
            """);

        if (status != null && !status.isBlank()) {
            jpql.append("""
                AND UPPER(p.paymentStatus) = :status
                """);
        }

        if (search != null && !search.isBlank()) {
            jpql.append("""
                AND (
                    LOWER(COALESCE(p.bookingId, ''))
                        LIKE :search
                    OR LOWER(COALESCE(g.firstName, ''))
                        LIKE :search
                    OR LOWER(COALESCE(g.lastName, ''))
                        LIKE :search
                    OR LOWER(COALESCE(g.phoneNumber, ''))
                        LIKE :search
                    OR LOWER(COALESCE(g.roomName, ''))
                        LIKE :search
                    OR LOWER(COALESCE(p.razorpayPaymentId, ''))
                        LIKE :search
                )
                """);
        }

        jpql.append("""
            ORDER BY p.createdAt DESC
            """);

        TypedQuery<AdminPaymentDTO> query =
                entityManager.createQuery(
                        jpql.toString(),
                        AdminPaymentDTO.class
                );

        if (status != null && !status.isBlank()) {
            query.setParameter(
                    "status",
                    status.trim().toUpperCase()
            );
        }

        if (search != null && !search.isBlank()) {
            query.setParameter(
                    "search",
                    "%" + search.trim().toLowerCase() + "%"
            );
        }

        return query.getResultList();
    }

    public List<Object[]> getCottagePerformance() {
        LocalDate today = LocalDate.now();

        LocalDateTime weekStart = today
                .with(DayOfWeek.MONDAY)
                .atStartOfDay();

        LocalDateTime monthStart = today
                .withDayOfMonth(1)
                .atStartOfDay();

        return entityManager.createQuery("""
            SELECT
                g.roomName,
                SUM(
                    CASE
                        WHEN p.paymentDate >= :weekStart
                        THEN 1 ELSE 0
                    END
                ),
                SUM(
                    CASE
                        WHEN p.paymentDate >= :weekStart
                        THEN p.amount ELSE 0
                    END
                ),
                SUM(
                    CASE
                        WHEN p.paymentDate >= :monthStart
                        THEN 1 ELSE 0
                    END
                ),
                SUM(
                    CASE
                        WHEN p.paymentDate >= :monthStart
                        THEN p.amount ELSE 0
                    END
                )
            FROM Payment p
            JOIN GuestDetails g
                ON g.id = p.guestId
            WHERE UPPER(p.paymentStatus) = 'CAPTURED'
            GROUP BY g.roomName
            ORDER BY g.roomName
            """, Object[].class)
                .setParameter("weekStart", weekStart)
                .setParameter("monthStart", monthStart)
                .getResultList();
    }

    public long getWeeklyPaymentCount() {
        LocalDate today = LocalDate.now();

        LocalDateTime start = today
                .with(DayOfWeek.MONDAY)
                .atStartOfDay();

        return entityManager.createQuery("""
            SELECT COUNT(p)
            FROM Payment p
            WHERE UPPER(p.paymentStatus) = 'CAPTURED'
              AND p.paymentDate >= :start
            """, Long.class)
                .setParameter("start", start)
                .getSingleResult();
    }

    public long getMonthlyPaymentCount() {
        LocalDate today = LocalDate.now();

        LocalDateTime start = today
                .withDayOfMonth(1)
                .atStartOfDay();

        return entityManager.createQuery("""
            SELECT COUNT(p)
            FROM Payment p
            WHERE UPPER(p.paymentStatus) = 'CAPTURED'
              AND p.paymentDate >= :start
            """, Long.class)
                .setParameter("start", start)
                .getSingleResult();
    }
}
