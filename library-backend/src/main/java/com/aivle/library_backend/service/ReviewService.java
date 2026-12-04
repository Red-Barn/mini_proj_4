
package com.aivle.library_backend.service;

import com.aivle.library_backend.domain.Review;
import com.aivle.library_backend.dto.*;
import com.aivle.library_backend.repository.ReviewRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ReviewService {

    private final ReviewRepository reviewRepository;

    public ReviewService(ReviewRepository reviewRepository) {
        this.reviewRepository = reviewRepository;
    }

    // 후기 등록
    @Transactional
    public ReviewResponse createReview(
            Long bookId, ReviewCreateRequest request) {

        Review review = new Review(
                bookId,
                request.userId(),
                request.content(),
                request.rating()
        );

        Review savedReview = reviewRepository.saveAndFlush(review);

        return ReviewResponse.from(savedReview);
    }

    // 도서별 후기 목록 조회
    public List<ReviewResponse> getReviewsByBook(Long bookId) {

        return reviewRepository
                .findByBookIdOrderByCreatedAtDesc(bookId)
                .stream()
                .map(ReviewResponse::from)
                .toList();
    }

    // 후기 상세 조회
    public ReviewResponse getReview(Long reviewId) {

        Review review = findReview(reviewId);

        return ReviewResponse.from(review);
    }

    // 후기 수정
    @Transactional
    public ReviewResponse updateReview(
            Long reviewId, ReviewUpdateRequest request) {

        Review review = findReview(reviewId);

        review.update(
                request.content(),
                request.rating()
        );

        reviewRepository.flush();

        return ReviewResponse.from(review);
    }

    // 후기 삭제
    @Transactional
    public void deleteReview(Long reviewId) {

        Review review = findReview(reviewId);

        reviewRepository.delete(review);
    }

    // 공통 후기 조회
    private Review findReview(Long reviewId) {

        return reviewRepository.findById(reviewId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "존재하지 않는 후기입니다."
                        )
                );
    }
}
