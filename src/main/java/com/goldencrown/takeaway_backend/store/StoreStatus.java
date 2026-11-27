package com.goldencrown.takeaway_backend.store;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Whether online orders can be placed right now, as shown to customers and
 * enforced when an order is submitted.
 *
 * @param acceptingOrders  true while open: orders are prepared straight away
 * @param preOrderOpensAt  when set, the shop is closed but opens later today
 *                         and pre-orders for that time are being taken
 * @param paused           staff have paused online orders
 * @param label            short customer-facing summary, e.g. "Open now · until 11pm"
 * @param todayHoursOpen   today's opening time (null if closed today)
 * @param todayHoursClose  today's closing time (null if closed today)
 * @param pauseMode        current manual pause (admin use)
 * @param specialOpenDate  extra opening day set by staff, if still upcoming (admin use)
 */
public record StoreStatus(
        boolean acceptingOrders,
        LocalDateTime preOrderOpensAt,
        boolean paused,
        String label,
        LocalTime todayHoursOpen,
        LocalTime todayHoursClose,
        PauseMode pauseMode,
        LocalDate specialOpenDate,
        LocalTime specialOpenFrom,
        LocalTime specialOpenTo) {

    public boolean canOrder() {
        return acceptingOrders || preOrderOpensAt != null;
    }
}
