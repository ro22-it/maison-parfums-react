package ru.maisonparfums.offer;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PriceSyncRunRepository extends JpaRepository<PriceSyncRun, Long> {
    List<PriceSyncRun> findTop10ByOrderByStartedAtDesc();
}
