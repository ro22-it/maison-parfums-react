package ru.maisonparfums.review;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.maisonparfums.common.BusinessException;
import ru.maisonparfums.common.ErrorCode;
import ru.maisonparfums.perfume.PerfumeRepository;
import ru.maisonparfums.user.UserRepository;

import java.time.Instant;
import java.util.List;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final PerfumeRepository perfumeRepository;
    private final UserRepository userRepository;

    public ReviewService(ReviewRepository reviewRepository, PerfumeRepository perfumeRepository,
                         UserRepository userRepository) {
        this.reviewRepository = reviewRepository;
        this.perfumeRepository = perfumeRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public ReviewsResponse listForPerfume(Long perfumeId) {
        if (!perfumeRepository.existsById(perfumeId)) {
            throw new BusinessException(ErrorCode.PERFUME_NOT_FOUND);
        }
        List<ReviewDto> reviews = reviewRepository.findByPerfumeIdWithAuthor(perfumeId).stream()
                .map(row -> new ReviewDto((Long) row[0], (Integer) row[1], (String) row[2],
                        (String) row[4], (Instant) row[3]))
                .toList();
        Double average = reviews.isEmpty() ? null
                : reviews.stream().mapToInt(ReviewDto::rating).average().orElse(0);
        return new ReviewsResponse(reviews, reviews.size(), average);
    }

    @Transactional
    public ReviewDto create(Long userId, Long perfumeId, ReviewCreateRequest request) {
        if (!perfumeRepository.existsById(perfumeId)) {
            throw new BusinessException(ErrorCode.PERFUME_NOT_FOUND);
        }
        if (reviewRepository.existsByUserIdAndPerfumeId(userId, perfumeId)) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "Вы уже оставили отзыв на этот аромат");
        }
        Review review = reviewRepository.save(
                new Review(userId, perfumeId, request.rating(), request.reviewText()));
        String authorName = userRepository.findById(userId)
                .map(u -> u.getDisplayName()).orElse("Пользователь");
        return new ReviewDto(review.getId(), review.getRating(), review.getReviewText(),
                authorName, review.getCreatedAt());
    }
}
