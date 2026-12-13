package ru.maisonparfums.perfume;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.security.access.prepost.PreAuthorize;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.maisonparfums.common.PageResponse;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class PerfumeController {

    private final PerfumeService perfumeService;

    public PerfumeController(PerfumeService perfumeService) {
        this.perfumeService = perfumeService;
    }

    @GetMapping("/perfumes")
    public PageResponse<PerfumeListItem> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "24") int size,
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) String gender,
            @RequestParam(required = false) String family,
            @RequestParam(required = false) Boolean available,
            @RequestParam(defaultValue = "name") String sort,
            @RequestParam(defaultValue = "asc") String direction) {
        return perfumeService.list(page, size, query, brand, gender, family, available, sort, direction);
    }

    @GetMapping("/perfumes/{id}")
    public PerfumeDetail detail(@PathVariable Long id) {
        return perfumeService.detail(id);
    }

    @PutMapping("/perfumes/{id}/shop-price")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public ShopPriceDto updateShopPrice(@PathVariable Long id, @Valid @RequestBody ShopPriceRequest request) {
        return perfumeService.updateShopPrice(id, request.price());
    }

    @GetMapping("/brands")
    public List<String> brands() {
        return perfumeService.brands();
    }

    @GetMapping("/notes")
    public List<String> notes() {
        return perfumeService.notes();
    }
}
