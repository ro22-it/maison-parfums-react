package ru.maisonparfums.favorite;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.maisonparfums.config.AuthenticatedUser;
import ru.maisonparfums.perfume.PerfumeListItem;

import java.util.List;

@RestController
@RequestMapping("/api/v1/favorites")
public class FavoriteController {

    private final FavoriteService favoriteService;

    public FavoriteController(FavoriteService favoriteService) {
        this.favoriteService = favoriteService;
    }

    @GetMapping
    public List<PerfumeListItem> list(@AuthenticationPrincipal AuthenticatedUser principal) {
        return favoriteService.list(principal.id());
    }

    @PutMapping("/{perfumeId}")
    public void add(@PathVariable Long perfumeId, @AuthenticationPrincipal AuthenticatedUser principal) {
        favoriteService.add(principal.id(), perfumeId);
    }

    @DeleteMapping("/{perfumeId}")
    public void remove(@PathVariable Long perfumeId, @AuthenticationPrincipal AuthenticatedUser principal) {
        favoriteService.remove(principal.id(), perfumeId);
    }
}
