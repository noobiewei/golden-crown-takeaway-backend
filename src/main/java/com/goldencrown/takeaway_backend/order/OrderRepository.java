package com.goldencrown.takeaway_backend.order;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findAllByOrderByCreatedAtDesc();

    // Used for anything staff-facing (admin list, notifications, printing) so a
    // card order still awaiting/abandoning payment never shows up as real —
    // cash orders have no payment step, so they're included regardless of
    // paymentStatus (which stays UNPAID for them forever).
    List<Order> findByPaymentMethodOrPaymentStatusOrderByCreatedAtDesc(
            PaymentMethod paymentMethod, PaymentStatus paymentStatus);

    // Same staff-facing visibility rule as above, limited to orders created
    // in [start, end) — used by the admin page's date filter.
    @Query("""
            SELECT o FROM Order o
            WHERE (o.paymentMethod = :cash OR o.paymentStatus = :paid)
              AND o.createdAt >= :start AND o.createdAt < :end
            ORDER BY o.createdAt DESC
            """)
    List<Order> findStaffVisibleBetween(
            @Param("cash") PaymentMethod cash,
            @Param("paid") PaymentStatus paid,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    Optional<Order> findByStripeSessionId(String stripeSessionId);
    Optional<Order> findByOrderToken(String orderToken);
}
