package com.goldencrown.takeaway_backend.store;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;

@Service
public class StoreStatusService {

    public static final ZoneId UK = ZoneId.of("Europe/London");

    private final StoreSettingsRepository repository;

    public StoreStatusService(StoreSettingsRepository repository) {
        this.repository = repository;
    }

    public LocalDateTime now() {
        return LocalDateTime.now(UK);
    }

    public StoreSettings settings() {
        return repository.findById(StoreSettings.SINGLETON_ID).orElseGet(StoreSettings::new);
    }

    public StoreStatus currentStatus() {
        return statusAt(now(), settings());
    }

    @Transactional
    public StoreStatus pause(boolean untilResumed) {
        StoreSettings settings = settings();
        LocalDate today = now().toLocalDate();
        settings.setPause(untilResumed ? PauseMode.UNTIL_RESUMED : PauseMode.TODAY, today);
        repository.save(settings);
        return statusAt(now(), settings);
    }

    @Transactional
    public StoreStatus resume() {
        StoreSettings settings = settings();
        settings.setPause(PauseMode.NONE, null);
        repository.save(settings);
        return statusAt(now(), settings);
    }

    @Transactional
    public StoreStatus setSpecialOpening(LocalDate date, LocalTime from, LocalTime to) {
        if (date == null) throw new IllegalArgumentException("Please choose a date");
        if (date.isBefore(now().toLocalDate())) throw new IllegalArgumentException("That date has already passed");
        LocalTime open = from != null ? from : OpeningHours.SUNDAY_HOURS.open();
        LocalTime close = to != null ? to : OpeningHours.SUNDAY_HOURS.close();
        if (!open.isBefore(close)) throw new IllegalArgumentException("Opening time must be before closing time");

        StoreSettings settings = settings();
        settings.setSpecialOpening(date, open, close);
        // Opening specially today should also lift a "pause for today".
        if (date.equals(now().toLocalDate()) && settings.getPauseMode() == PauseMode.TODAY) {
            settings.setPause(PauseMode.NONE, null);
        }
        repository.save(settings);
        return statusAt(now(), settings);
    }

    @Transactional
    public StoreStatus clearSpecialOpening() {
        StoreSettings settings = settings();
        settings.setSpecialOpening(null, null, null);
        repository.save(settings);
        return statusAt(now(), settings);
    }

    /** Hours for a given date, taking an extra opening day into account. Null = closed. */
    static OpeningHours.Hours hoursOn(LocalDate date, StoreSettings settings) {
        if (date.equals(settings.getSpecialOpenDate())
                && settings.getSpecialOpenFrom() != null && settings.getSpecialOpenTo() != null) {
            return new OpeningHours.Hours(settings.getSpecialOpenFrom(), settings.getSpecialOpenTo());
        }
        return OpeningHours.forDay(date.getDayOfWeek());
    }

    static boolean isPausedOn(LocalDate date, StoreSettings settings) {
        return switch (settings.getPauseMode()) {
            case UNTIL_RESUMED -> true;
            case TODAY -> date.equals(settings.getPausedOn());
            case NONE -> false;
        };
    }

    static StoreStatus statusAt(LocalDateTime now, StoreSettings settings) {
        LocalDate today = now.toLocalDate();
        LocalTime time = now.toLocalTime();
        OpeningHours.Hours todayHours = hoursOn(today, settings);
        boolean paused = isPausedOn(today, settings);

        boolean open = false;
        LocalDateTime preOrderOpensAt = null;
        String label;

        if (paused) {
            label = settings.getPauseMode() == PauseMode.TODAY
                    ? "Online orders paused today · " + nextOpeningLabel(now, settings, today.plusDays(1))
                    : "Online orders are currently paused";
        } else if (todayHours != null && !time.isBefore(todayHours.open()) && time.isBefore(todayHours.close())) {
            open = true;
            label = "Open now · until " + formatTime(todayHours.close());
        } else if (todayHours != null && time.isBefore(todayHours.open())) {
            if (!time.isBefore(OpeningHours.PRE_ORDERS_FROM)) {
                preOrderOpensAt = today.atTime(todayHours.open());
                label = "Pre-orders open · we open today at " + formatTime(todayHours.open());
            } else {
                label = "Closed · opens today at " + formatTime(todayHours.open());
            }
        } else {
            label = "Closed · " + nextOpeningLabel(now, settings, today.plusDays(1));
        }

        boolean specialStillRelevant = settings.getSpecialOpenDate() != null
                && !settings.getSpecialOpenDate().isBefore(today);

        return new StoreStatus(
                open,
                preOrderOpensAt,
                paused,
                label,
                todayHours != null ? todayHours.open() : null,
                todayHours != null ? todayHours.close() : null,
                isPausedOn(today, settings) ? settings.getPauseMode() : PauseMode.NONE,
                specialStillRelevant ? settings.getSpecialOpenDate() : null,
                specialStillRelevant ? settings.getSpecialOpenFrom() : null,
                specialStillRelevant ? settings.getSpecialOpenTo() : null);
    }

    private static String nextOpeningLabel(LocalDateTime now, StoreSettings settings, LocalDate startFrom) {
        LocalDate today = now.toLocalDate();
        for (int i = 0; i < 8; i++) {
            LocalDate date = startFrom.plusDays(i);
            OpeningHours.Hours hours = hoursOn(date, settings);
            if (hours == null || isPausedOn(date, settings)) continue;
            String day = date.equals(today.plusDays(1))
                    ? "tomorrow"
                    : date.getDayOfWeek().getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.UK);
            return "opens " + day + " at " + formatTime(hours.open());
        }
        return "see you soon";
    }

    static String formatTime(LocalTime time) {
        int hour12 = time.getHour() % 12 == 0 ? 12 : time.getHour() % 12;
        String period = time.getHour() >= 12 ? "pm" : "am";
        return time.getMinute() == 0
                ? hour12 + period
                : hour12 + ":" + String.format("%02d", time.getMinute()) + period;
    }
}
