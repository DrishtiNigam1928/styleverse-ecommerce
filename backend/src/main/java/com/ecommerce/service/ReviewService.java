package com.ecommerce.service;

import com.ecommerce.entity.*;
import com.ecommerce.exception.BadRequestException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.*;
import lombok.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

public interface ReviewService {
    ReviewDTO addReview(Long userId, ReviewDTO request);
    List<ReviewDTO> getProductReviews(Long productId);
    void deleteReview(Long reviewId);

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    class ReviewDTO {
        private Long id;
        private Long productId;
        private Long userId;
        private String userName;
        private Integer rating;
        private String title;
        private String comment;
        private boolean verified;
        private LocalDateTime createdAt;
    }
}

@Service
@RequiredArgsConstructor
@Transactional
class ReviewServiceImpl implements ReviewService {

    private final ReviewRepository reviewRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;

    @Override
    public ReviewDTO addReview(Long userId, ReviewDTO request) {
        if (reviewRepository.existsByUserIdAndProductId(userId, request.getProductId()))
            throw new BadRequestException("You have already reviewed this product");

        User user = userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User", userId));
        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product", request.getProductId()));

        Review review = Review.builder()
                .user(user).product(product).rating(request.getRating())
                .title(request.getTitle()).comment(request.getComment()).build();
        Review saved = reviewRepository.save(review);

        // Update product rating
        Double avgRating = reviewRepository.getAverageRatingForProduct(request.getProductId());
        product.setRating(avgRating != null ? Math.round(avgRating * 10.0) / 10.0 : 0.0);
        product.setReviewCount(product.getReviewCount() + 1);
        productRepository.save(product);

        return mapToDTO(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReviewDTO> getProductReviews(Long productId) {
        return reviewRepository.findByProductId(productId).stream()
                .map(this::mapToDTO).collect(Collectors.toList());
    }

    @Override
    public void deleteReview(Long reviewId) {
        reviewRepository.deleteById(reviewId);
    }

    private ReviewDTO mapToDTO(Review r) {
        return ReviewDTO.builder()
                .id(r.getId()).productId(r.getProduct().getId())
                .userId(r.getUser().getId()).userName(r.getUser().getName())
                .rating(r.getRating()).title(r.getTitle()).comment(r.getComment())
                .verified(r.isVerified()).createdAt(r.getCreatedAt()).build();
    }
}
