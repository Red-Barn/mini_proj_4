
package com.aivle.library_backend.controller;

import com.aivle.library_backend.domain.Review;
import com.aivle.library_backend.service.ReviewService;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@RestController
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    // 18. 도서별 후기 목록 조회 (누구나)
    @GetMapping("/books/{id}/reviews")
    public List<Review> getReviewsByBook(
            @PathVariable Long id) {

        return reviewService.getReviewsByBook(id);
    }

    // 19. 후기 작성 (USER)
    @PostMapping("/books/{id}/reviews")
    public ResponseEntity<Review> createReview(
            @PathVariable Long id,
            @RequestBody Map<String, Object> request,
            HttpServletRequest httpRequest) {

        requireUserRole(httpRequest);

        Long userId = getCurrentUserId(httpRequest);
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

    // 20. 후기 수정 (작성자 또는 ADMIN)
    @PatchMapping("/reviews/{id}")
    public Review updateReview(
            @PathVariable Long id,
            @RequestBody Map<String, Object> request,
            HttpServletRequest httpRequest) {

        Long userId = getCurrentUserId(httpRequest);
        boolean isAdmin = httpRequest.isUserInRole("ADMIN");
        String content = getContent(request);

        return reviewService.updateReview(
                id,
                userId,
                isAdmin,
                content
        );
    }

    // 21. 후기 삭제 (작성자 또는 ADMIN)
    @DeleteMapping("/reviews/{id}")
    public ResponseEntity<Void> deleteReview(
            @PathVariable Long id,
            HttpServletRequest httpRequest) {

        Long userId = getCurrentUserId(httpRequest);
        boolean isAdmin = httpRequest.isUserInRole("ADMIN");

        reviewService.deleteReview(
                id,
                userId,
                isAdmin
        );

        return ResponseEntity.noContent().build();
    }

    // 22. 관리자 전체 후기 목록 조회 (ADMIN)
    @GetMapping("/admin/reviews")
    public List<Review> getAllReviews(
            HttpServletRequest httpRequest) {

        if (httpRequest.getUserPrincipal() == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "로그인이 필요합니다."
            );
        }

        if (!httpRequest.isUserInRole("ADMIN")) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "관리자만 접근할 수 있습니다."
            );
        }

        return reviewService.getAllReviews();
    }

    // 로그인 사용자 ID 확인
    private Long getCurrentUserId(
            HttpServletRequest httpRequest) {

        Principal principal = httpRequest.getUserPrincipal();

        if (principal == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "로그인이 필요합니다."
            );
        }

        try {
            return Long.valueOf(principal.getName());
        } catch (NumberFormatException e) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "사용자 ID를 확인할 수 없습니다."
            );
        }
    }

    // USER 권한 확인
    private void requireUserRole(
            HttpServletRequest httpRequest) {

        getCurrentUserId(httpRequest);

        if (!httpRequest.isUserInRole("USER")) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "일반 사용자 권한이 필요합니다."
            );
        }
    }

    // 후기 내용 추출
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