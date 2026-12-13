package ru.maisonparfums.inventory;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @PostMapping("/deliveries")
    @ResponseStatus(HttpStatus.CREATED)
    public DeliveryResponse createDelivery(@Valid @RequestBody DeliveryRequest request) {
        return inventoryService.createDelivery(request);
    }

    @GetMapping("/inventory")
    public List<InventoryItemDto> inventory() {
        return inventoryService.inventory();
    }

    @GetMapping("/inventory/movements")
    public List<InventoryMovementDto> movements(@RequestParam(defaultValue = "100") int limit) {
        return inventoryService.movements(limit);
    }

    @GetMapping("/inventory/batches")
    public List<ExpiringBatchDto> batches() {
        return inventoryService.batches();
    }

    @GetMapping("/inventory/expiring")
    public List<ExpiringBatchDto> expiring(@RequestParam(defaultValue = "30") int days) {
        return inventoryService.expiring(days);
    }

    @GetMapping("/inventory/stop-list")
    public List<StopListItemDto> stopList() {
        return inventoryService.stopList();
    }
}
