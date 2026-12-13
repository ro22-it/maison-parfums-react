package ru.maisonparfums.offer;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/offers")
public class PriceFeedController {

    private final PriceFeedSyncService syncService;

    public PriceFeedController(PriceFeedSyncService syncService) {
        this.syncService = syncService;
    }

    @PostMapping("/sync")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public PriceFeedSyncService.SyncResult sync() {
        return syncService.syncAll();
    }

    @GetMapping("/sync-runs")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public List<PriceSyncRun> recentRuns() {
        return syncService.recentRuns();
    }
}
