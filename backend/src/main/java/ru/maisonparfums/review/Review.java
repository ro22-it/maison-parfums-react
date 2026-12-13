package ru.maisonparfums.review;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "reviews")
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "perfume_id", nullable = false)
    private Long perfumeId;

    @Column(nullable = false)
    private int rating;

    @Column(name = "review_text", nullable = false, length = 1000)
    private String reviewText;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected Review() {
    }

    public Review(Long userId, Long perfumeId, int rating, String reviewText) {
        this.userId = userId;
        this.perfumeId = perfumeId;
        this.rating = rating;
        this.reviewText = reviewText;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public Long getPerfumeId() { return perfumeId; }
    public int getRating() { return rating; }
    public String getReviewText() { return reviewText; }
    public Instant getCreatedAt() { return createdAt; }
}
