package ru.maisonparfums.offer;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class OfferController {

    private final OfferService offerService;

    public OfferController(OfferService offerService) {
        this.offerService = offerService;
    }

    @GetMapping("/perfumes/offers")
    public Map<Long, List<OfferDto>> catalogOffers(@RequestParam List<Long> ids) {
        return offerService.offersForCatalog(ids);
    }

    @GetMapping("/perfumes/{id}/offers")
    public List<OfferDto> offers(@PathVariable Long id) {
        return offerService.offersForPerfume(id);
    }

    @PostMapping("/offers")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public OfferDto create(@Valid @RequestBody OfferCreateRequest request) {
        return offerService.create(request);
    }
}
