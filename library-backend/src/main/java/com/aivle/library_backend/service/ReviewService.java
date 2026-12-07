
package com.aivle.library_backend.service;

import com.aivle.library_backend.domain.Review;
import com.aivle.library_backend.repository.ReviewRepository;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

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

        validateContent(content);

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

    // 관리자 전체 후기 목록 조회
    public List<Review> getAllReviews() {

        return reviewRepository.findAll(
                Sort.by(Sort.Direction.DESC, "createdAt")
        );
    }

    // 후기 수정 (작성자 또는 ADMIN)
    @Transactional
    public Review updateReview(
            Long reviewId, Long userId,
            boolean isAdmin, String content) {

        Review review = findReview(reviewId);

        if (!review.getUserId().equals(userId) && !isAdmin) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "후기 수정 권한이 없습니다."
            );
        }

        validateContent(content);

        review.update(content);

        reviewRepository.flush();

        return review;
    }

    // 후기 삭제 (작성자 또는 ADMIN)
    @Transactional
    public void deleteReview(
            Long reviewId, Long userId, boolean isAdmin) {

        Review review = findReview(reviewId);

        if (!review.getUserId().equals(userId) && !isAdmin) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "후기 삭제 권한이 없습니다."
            );
        }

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

    // 후기 내용 검증
    private void validateContent(String content) {

        if (content == null || content.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "후기 내용을 입력해주세요."
            );
        }

        if (content.length() > 2000) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "후기는 2000자 이하여야 합니다."
            );
        }
    }
}
