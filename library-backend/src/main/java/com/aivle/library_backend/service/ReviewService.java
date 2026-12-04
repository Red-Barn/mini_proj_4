
package com.aivle.library_backend.service;

import com.aivle.library_backend.domain.Review;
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
    public Review createReview(
            Long bookId, Long userId, String content) {

        Review review = new Review(
                bookId,
                userId,
                content
        );

        return reviewRepository.saveAndFlush(review);
    }

    // 도서별 후기 목록 조회
    public List<Review> getReviewsByBook(Long bookId) {

        return reviewRepository
                .findByBookIdOrderByCreatedAtDesc(bookId);
    }

    // 후기 상세 조회
    public Review getReview(Long reviewId) {

        return findReview(reviewId);
    }

    // 후기 수정
    @Transactional
    public Review updateReview(
            Long reviewId, String content) {

        Review review = findReview(reviewId);

        review.update(content);

        reviewRepository.flush();

        return review;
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
