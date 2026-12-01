package com.goldencrown.takeaway_backend.store;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Map;

/** The shop's normal weekly opening hours (UK time). */
public final class OpeningHours {

    public record Hours(LocalTime open, LocalTime close) {}

    private static final Hours EVENING = new Hours(LocalTime.of(17, 0), LocalTime.of(23, 0));

    /** Bank holidays follow Sunday hours — also the default for an extra opening day. */
    public static final Hours SUNDAY_HOURS = new Hours(LocalTime.of(17, 0), LocalTime.of(22, 30));

    // Days missing from this map are closed all day (Monday).
    private static final Map<DayOfWeek, Hours> WEEKLY = Map.of(
            DayOfWeek.TUESDAY, EVENING,
            DayOfWeek.WEDNESDAY, EVENING,
            DayOfWeek.THURSDAY, EVENING,
            DayOfWeek.FRIDAY, EVENING,
            DayOfWeek.SATURDAY, EVENING,
            DayOfWeek.SUNDAY, SUNDAY_HOURS
    );

    /** Pre-orders for the same evening are accepted from this time of day. */
    public static final LocalTime PRE_ORDERS_FROM = LocalTime.of(16, 0);

    private OpeningHours() {}

    /** Normal hours for this day of the week, or null when normally closed. */
    public static Hours forDay(DayOfWeek day) {
        return WEEKLY.get(day);
    }
}
