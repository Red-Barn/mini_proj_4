
package com.aivle.library_backend.controller;

import com.aivle.library_backend.domain.Review;
import com.aivle.library_backend.service.ReviewService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    // 후기 등록
    @PostMapping("/books/{bookId}/reviews")
    public ResponseEntity<Review> createReview(
            @PathVariable Long bookId,
            @RequestBody Map<String, Object> request) {

        Long userId = Long.valueOf(
                request.get("userId").toString()
        );

        String content = request.get("content").toString();

        Review review = reviewService.createReview(
                bookId,
                userId,
                content
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(review);
    }

    // 도서별 후기 목록 조회
    @GetMapping("/books/{bookId}/reviews")
    public List<Review> getReviewsByBook(
            @PathVariable Long bookId) {

        return reviewService.getReviewsByBook(bookId);
    }

    // 후기 상세 조회
    @GetMapping("/reviews/{reviewId}")
    public Review getReview(
            @PathVariable Long reviewId) {

        return reviewService.getReview(reviewId);
    }

    // 후기 수정
    @PatchMapping("/reviews/{reviewId}")
    public Review updateReview(
            @PathVariable Long reviewId,
            @RequestBody Map<String, Object> request) {

        String content = request.get("content").toString();

        return reviewService.updateReview(reviewId, content);
    }

    // 후기 삭제
    @DeleteMapping("/reviews/{reviewId}")
    public ResponseEntity<Void> deleteReview(
            @PathVariable Long reviewId) {

        reviewService.deleteReview(reviewId);

        return ResponseEntity.noContent().build();
    }
}
