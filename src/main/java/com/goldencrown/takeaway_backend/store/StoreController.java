package com.goldencrown.takeaway_backend.store;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalTime;

@RestController
public class StoreController {

    private final StoreStatusService storeStatusService;

    public StoreController(StoreStatusService storeStatusService) {
        this.storeStatusService = storeStatusService;
    }

    /** Public: lets the website show open/closed and decide whether checkout is allowed. */
    @GetMapping("/api/store/status")
    public StoreStatus status() {
        return storeStatusService.currentStatus();
    }

    // ---- Admin controls (secured by the /api/admin/** rule) ----

    @GetMapping("/api/admin/store/status")
    public StoreStatus adminStatus() {
        return storeStatusService.currentStatus();
    }

    public record PauseRequest(boolean untilResumed) {}

    @PostMapping("/api/admin/store/pause")
    public StoreStatus pause(@RequestBody PauseRequest request) {
        return storeStatusService.pause(request.untilResumed());
    }

    @PostMapping("/api/admin/store/resume")
    public StoreStatus resume() {
        return storeStatusService.resume();
    }

    public record SpecialOpeningRequest(
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            LocalTime from,
            LocalTime to) {}

    @PutMapping("/api/admin/store/special-opening")
    public StoreStatus setSpecialOpening(@RequestBody SpecialOpeningRequest request) {
        return storeStatusService.setSpecialOpening(request.date(), request.from(), request.to());
    }

    @DeleteMapping("/api/admin/store/special-opening")
    public StoreStatus clearSpecialOpening() {
        return storeStatusService.clearSpecialOpening();
    }
}
