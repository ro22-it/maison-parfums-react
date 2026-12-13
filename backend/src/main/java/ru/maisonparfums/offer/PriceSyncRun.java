package ru.maisonparfums.offer;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "price_sync_runs")
public class PriceSyncRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "trigger_type", nullable = false)
    private String triggerType;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "finished_at", nullable = false)
    private Instant finishedAt;

    @Column(name = "configured_stores", nullable = false)
    private int configuredStores;

    @Column(name = "updated_offers", nullable = false)
    private int updatedOffers;

    @Column(name = "failed_stores", nullable = false)
    private int failedStores;

    protected PriceSyncRun() {
    }

    public PriceSyncRun(String triggerType, Instant startedAt, Instant finishedAt,
                        int configuredStores, int updatedOffers, int failedStores) {
        this.triggerType = triggerType;
        this.startedAt = startedAt;
        this.finishedAt = finishedAt;
        this.configuredStores = configuredStores;
        this.updatedOffers = updatedOffers;
        this.failedStores = failedStores;
    }

    public Long getId() { return id; }
    public String getTriggerType() { return triggerType; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getFinishedAt() { return finishedAt; }
    public int getConfiguredStores() { return configuredStores; }
    public int getUpdatedOffers() { return updatedOffers; }
    public int getFailedStores() { return failedStores; }
}
