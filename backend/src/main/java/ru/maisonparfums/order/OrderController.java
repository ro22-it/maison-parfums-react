package ru.maisonparfums.order;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.maisonparfums.config.AuthenticatedUser;

import java.util.List;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderDto create(@AuthenticationPrincipal AuthenticatedUser principal,
                           @Valid @RequestBody OrderCreateRequest request) {
        return orderService.create(principal.id(), request);
    }

    @GetMapping
    public List<OrderDto> list(@AuthenticationPrincipal AuthenticatedUser principal,
                               @RequestParam(required = false) String status) {
        return orderService.list(principal.id(), isManagerOrAdmin(principal), status);
    }

    @GetMapping("/{id}")
    public OrderDto detail(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser principal) {
        return orderService.detail(principal.id(), isManagerOrAdmin(principal), id);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public OrderDto changeStatus(@PathVariable Long id, @Valid @RequestBody OrderStatusRequest request) {
        return orderService.changeStatus(id, request);
    }

    private boolean isManagerOrAdmin(AuthenticatedUser principal) {
        return "MANAGER".equals(principal.role()) || "ADMIN".equals(principal.role());
    }
}
