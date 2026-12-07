
package com.aivle.library_backend.controller;

import com.aivle.library_backend.domain.Review;
import com.aivle.library_backend.service.ReviewService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    // 18. 도서별 후기 목록 조회
    @GetMapping("/books/{id}/reviews")
    public List<Review> getReviewsByBook(
            @PathVariable Long id) {

        return reviewService.getReviewsByBook(id);
    }

    // 19. 후기 작성
    @PostMapping("/books/{id}/reviews")
    public ResponseEntity<Review> createReview(
            @PathVariable Long id,
            @RequestBody Map<String, Object> request) {

        Long userId = getUserId(request);
        String content = getContent(request);

        Review review = reviewService.createReview(
                id,
                userId,
                content
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(review);
    }

    // 20. 후기 수정
    @PatchMapping("/reviews/{id}")
    public Review updateReview(
            @PathVariable Long id,
            @RequestBody Map<String, Object> request) {

        Long userId = getUserId(request);
        String content = getContent(request);

        return reviewService.updateReview(
                id,
                userId,
                content
        );
    }

    // 21. 후기 삭제
    @DeleteMapping("/reviews/{id}")
    public ResponseEntity<Void> deleteReview(
            @PathVariable Long id,
            @RequestParam Long userId) {

        reviewService.deleteReview(id, userId);

        return ResponseEntity.noContent().build();
    }

    // 22. 관리자 전체 후기 목록 조회
    @GetMapping("/admin/reviews")
    public List<Review> getAllReviews(
            @RequestParam Long userId) {

        return reviewService.getAllReviews(userId);
    }

    // 요청에서 사용자 ID 추출
    private Long getUserId(Map<String, Object> request) {

        Object value = request.get("userId");

        if (value == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "사용자 ID가 필요합니다."
            );
        }

        try {
            return Long.valueOf(value.toString());
        } catch (NumberFormatException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "사용자 ID는 숫자여야 합니다."
            );
        }
    }

    // 요청에서 후기 내용 추출
    private String getContent(Map<String, Object> request) {

        Object content = request.get("content");

        if (!(content instanceof String)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "후기 내용을 입력해주세요."
            );
        }

        return (String) content;
    }
}
