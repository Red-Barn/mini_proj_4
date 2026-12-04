
package com.aivle.library_backend.controller;

import com.aivle.library_backend.dto.*;
import com.aivle.library_backend.service.ReviewService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Validated
@RequestMapping("/api")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    // 후기 등록
    @PostMapping("/books/{bookId}/reviews")
    public ResponseEntity<ReviewResponse> createReview(
            @PathVariable @Positive Long bookId,
            @Valid @RequestBody ReviewCreateRequest request) {

        ReviewResponse response =
                reviewService.createReview(bookId, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // 도서별 후기 목록 조회
    @GetMapping("/books/{bookId}/reviews")
    public List<ReviewResponse> getReviewsByBook(
            @PathVariable @Positive Long bookId) {

        return reviewService.getReviewsByBook(bookId);
    }

    // 후기 상세 조회
    @GetMapping("/reviews/{reviewId}")
    public ReviewResponse getReview(
            @PathVariable @Positive Long reviewId) {

        return reviewService.getReview(reviewId);
    }

    // 후기 수정
    @PatchMapping("/reviews/{reviewId}")
    public ReviewResponse updateReview(
            @PathVariable @Positive Long reviewId,
            @Valid @RequestBody ReviewUpdateRequest request) {

        return reviewService.updateReview(reviewId, request);
    }

    // 후기 삭제
    @DeleteMapping("/reviews/{reviewId}")
    public ResponseEntity<Void> deleteReview(
            @PathVariable @Positive Long reviewId) {

        reviewService.deleteReview(reviewId);

        return ResponseEntity.noContent().build();
    }
}
