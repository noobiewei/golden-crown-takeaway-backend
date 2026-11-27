package com.goldencrown.takeaway_backend.store;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Single-row table holding the manual overrides staff set from the admin page.
 * Overrides tied to a date (pause for today, extra opening day) simply stop
 * applying once that date has passed, so nothing needs to be reset by hand.
 */
@Entity
@Table(name = "store_settings")
public class StoreSettings {

    public static final long SINGLETON_ID = 1L;

    @Id
    private Long id = SINGLETON_ID;

    @Enumerated(EnumType.STRING)
    private PauseMode pauseMode = PauseMode.NONE;

    private LocalDate pausedOn;

    // An extra (or changed) opening on one specific date — e.g. a bank
    // holiday Monday, when the shop is normally closed.
    private LocalDate specialOpenDate;
    private LocalTime specialOpenFrom;
    private LocalTime specialOpenTo;

    public Long getId() { return id; }
    public PauseMode getPauseMode() { return pauseMode == null ? PauseMode.NONE : pauseMode; }
    public LocalDate getPausedOn() { return pausedOn; }
    public LocalDate getSpecialOpenDate() { return specialOpenDate; }
    public LocalTime getSpecialOpenFrom() { return specialOpenFrom; }
    public LocalTime getSpecialOpenTo() { return specialOpenTo; }

    public void setPause(PauseMode pauseMode, LocalDate pausedOn) {
        this.pauseMode = pauseMode;
        this.pausedOn = pausedOn;
    }

    public void setSpecialOpening(LocalDate date, LocalTime from, LocalTime to) {
        this.specialOpenDate = date;
        this.specialOpenFrom = from;
        this.specialOpenTo = to;
    }
}
