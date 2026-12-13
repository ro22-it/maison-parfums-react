package ru.maisonparfums.review;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    @Query("SELECT r.id, r.rating, r.reviewText, r.createdAt, u.displayName " +
            "FROM Review r JOIN User u ON u.id = r.userId " +
            "WHERE r.perfumeId = :perfumeId ORDER BY r.createdAt DESC")
    List<Object[]> findByPerfumeIdWithAuthor(@Param("perfumeId") Long perfumeId);

    boolean existsByUserIdAndPerfumeId(Long userId, Long perfumeId);
}
