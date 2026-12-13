package ru.maisonparfums.review;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.maisonparfums.config.AuthenticatedUser;

@RestController
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping("/api/v1/perfumes/{id}/reviews")
    public ReviewsResponse list(@PathVariable Long id) {
        return reviewService.listForPerfume(id);
    }

    @PostMapping("/api/v1/perfumes/{id}/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewDto create(@PathVariable Long id,
                            @AuthenticationPrincipal AuthenticatedUser principal,
                            @Valid @RequestBody ReviewCreateRequest request) {
        return reviewService.create(principal.id(), id, request);
    }
}
