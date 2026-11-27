package com.goldencrown.takeaway_backend.store;

public enum PauseMode {
    /** Taking orders as normal (subject to opening hours). */
    NONE,
    /** Paused for the rest of the day in {@link StoreSettings#getPausedOn()}; resumes automatically the next day. */
    TODAY,
    /** Paused until staff turn online orders back on. */
    UNTIL_RESUMED
}
