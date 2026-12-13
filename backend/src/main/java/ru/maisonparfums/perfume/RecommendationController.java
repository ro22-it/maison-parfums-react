package ru.maisonparfums.perfume;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class RecommendationController {

    private final RecommendationService recommendationService;

    public RecommendationController(RecommendationService recommendationService) {
        this.recommendationService = recommendationService;
    }

    @GetMapping("/api/v1/recommendations/hot")
    public List<HotRecommendationDto> hot() {
        return recommendationService.hot();
    }
}
