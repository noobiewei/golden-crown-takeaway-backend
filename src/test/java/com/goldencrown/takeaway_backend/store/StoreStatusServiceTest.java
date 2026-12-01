package com.goldencrown.takeaway_backend.store;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

/** Opening-hours rules, tested without a database. 30 Nov 2026 is a Monday. */
class StoreStatusServiceTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 30);
    private static final LocalDate TUESDAY = MONDAY.plusDays(1);
    private static final LocalDate SUNDAY = MONDAY.minusDays(1);

    private static StoreStatus at(LocalDate date, int hour, int minute, StoreSettings settings) {
        return StoreStatusService.statusAt(LocalDateTime.of(date, LocalTime.of(hour, minute)), settings);
    }

    private static StoreStatus at(LocalDate date, int hour, int minute) {
        return at(date, hour, minute, new StoreSettings());
    }

    @Test
    void openDuringNormalHours() {
        StoreStatus s = at(TUESDAY, 18, 0);
        assertTrue(s.acceptingOrders());
        assertNull(s.preOrderOpensAt());
        assertEquals("Open now · until 11pm", s.label());
    }

    @Test
    void closingTimeEdges() {
        assertTrue(at(TUESDAY, 17, 0).acceptingOrders());
        assertTrue(at(TUESDAY, 22, 59).acceptingOrders());
        assertFalse(at(TUESDAY, 23, 0).canOrder());
        assertTrue(at(SUNDAY, 22, 29).acceptingOrders());
        assertFalse(at(SUNDAY, 22, 30).canOrder());
    }

    @Test
    void closedAllDayMonday() {
        StoreStatus s = at(MONDAY, 18, 0);
        assertFalse(s.canOrder());
        assertEquals("Closed · opens tomorrow at 5pm", s.label());
    }

    @Test
    void preOrdersFrom4pmUntilOpening() {
        StoreStatus morning = at(TUESDAY, 15, 59);
        assertFalse(morning.canOrder());
        assertEquals("Closed · opens today at 5pm", morning.label());

        StoreStatus afternoon = at(TUESDAY, 16, 0);
        assertTrue(at(TUESDAY, 16, 59).canOrder());
        assertFalse(afternoon.acceptingOrders());
        assertTrue(afternoon.canOrder());
        assertEquals(TUESDAY.atTime(17, 0), afternoon.preOrderOpensAt());
        assertEquals("Pre-orders open · we open today at 5pm", afternoon.label());
    }

    @Test
    void afterClosingPointsToNextOpenDay() {
        // Sunday night → Monday closed → Tuesday
        StoreStatus s = at(SUNDAY, 23, 0);
        assertFalse(s.canOrder());
        assertEquals("Closed · opens Tuesday at 5pm", s.label());
    }

    @Test
    void pauseForTodayBlocksOrdersAndExpiresTomorrow() {
        StoreSettings settings = new StoreSettings();
        settings.setPause(PauseMode.TODAY, TUESDAY);

        StoreStatus today = at(TUESDAY, 18, 0, settings);
        assertTrue(today.paused());
        assertFalse(today.canOrder());
        assertEquals("Online orders paused today · opens tomorrow at 5pm", today.label());

        StoreStatus tomorrow = at(TUESDAY.plusDays(1), 18, 0, settings);
        assertFalse(tomorrow.paused());
        assertTrue(tomorrow.acceptingOrders());
        assertEquals(PauseMode.NONE, tomorrow.pauseMode());
    }

    @Test
    void pauseUntilResumedBlocksEveryDay() {
        StoreSettings settings = new StoreSettings();
        settings.setPause(PauseMode.UNTIL_RESUMED, TUESDAY);
        StoreStatus s = at(TUESDAY.plusDays(5), 18, 0, settings);
        assertTrue(s.paused());
        assertFalse(s.canOrder());
        assertEquals("Online orders are currently paused", s.label());

        // Pre-orders are blocked too.
        assertFalse(at(TUESDAY, 16, 30, settings).canOrder());
    }

    @Test
    void extraOpeningOnBankHolidayMonday() {
        StoreSettings settings = new StoreSettings();
        settings.setSpecialOpening(MONDAY, LocalTime.of(17, 0), LocalTime.of(22, 30));

        assertTrue(at(MONDAY, 18, 0, settings).acceptingOrders());
        assertEquals(MONDAY.atTime(17, 0), at(MONDAY, 16, 30, settings).preOrderOpensAt());
        assertFalse(at(MONDAY, 22, 30, settings).canOrder());

        // Sunday night now points to the extra Monday opening.
        assertEquals("Closed · opens tomorrow at 5pm", at(SUNDAY, 23, 0, settings).label());
        assertEquals(MONDAY, at(SUNDAY, 23, 0, settings).specialOpenDate());

        // The following Monday is back to normal, and the old date is no longer reported.
        StoreStatus nextWeek = at(MONDAY.plusDays(7), 18, 0, settings);
        assertFalse(nextWeek.canOrder());
        assertNull(nextWeek.specialOpenDate());
    }

    @Test
    void formatsTimes() {
        assertEquals("5pm", StoreStatusService.formatTime(LocalTime.of(17, 0)));
        assertEquals("10:30pm", StoreStatusService.formatTime(LocalTime.of(22, 30)));
        assertEquals("12pm", StoreStatusService.formatTime(LocalTime.of(12, 0)));
    }
}
