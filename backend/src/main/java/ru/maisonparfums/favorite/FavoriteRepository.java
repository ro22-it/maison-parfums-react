package ru.maisonparfums.favorite;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FavoriteRepository extends JpaRepository<Favorite, Long> {

    List<Favorite> findByUserIdOrderByCreatedAtDesc(Long userId);

    boolean existsByUserIdAndPerfumeId(Long userId, Long perfumeId);

    Optional<Favorite> findByUserIdAndPerfumeId(Long userId, Long perfumeId);

    void deleteByUserIdAndPerfumeId(Long userId, Long perfumeId);
}
