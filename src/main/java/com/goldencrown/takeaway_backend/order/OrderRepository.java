package com.goldencrown.takeaway_backend.order;

import org.springframework.data.jpa.repository.JpaRepository;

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

    Optional<Order> findByStripeSessionId(String stripeSessionId);
    Optional<Order> findByOrderToken(String orderToken);
}
