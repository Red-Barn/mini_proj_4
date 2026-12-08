
package com.aivle.library_backend.service;

import com.aivle.library_backend.domain.Review;
import com.aivle.library_backend.domain.User;
import com.aivle.library_backend.domain.Role;
import com.aivle.library_backend.exception.CustomException;
import com.aivle.library_backend.exception.ErrorCode;
import com.aivle.library_backend.repository.BookRepository;
import com.aivle.library_backend.repository.ReviewRepository;
import com.aivle.library_backend.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ReviewService {

    public static final int MAX_CONTENT_LENGTH = 2000;

    private final ReviewRepository reviewRepository;
    private final UserRepository userRepository;
    private final BookRepository bookRepository;

    public ReviewService(
            ReviewRepository reviewRepository,
            UserRepository userRepository,
            BookRepository bookRepository) {
        this.reviewRepository = reviewRepository;
        this.userRepository = userRepository;
        this.bookRepository = bookRepository;
    }

    // 19. 후기 등록 (USER)
    @Transactional
    public Review createReview(Long bookId, Long userId, String content) {
        requireBook(bookId);

        User user = findUser(userId);

        if (user.getRole() != Role.USER) {
            throw new CustomException(ErrorCode.USER_ROLE_REQUIRED, "일반 사용자만 후기를 작성할 수 있습니다.");
        }

        validateContent(content);

        Review review = new Review(
                bookId,
                user.getId(),
                content
        );

        Review savedReview = reviewRepository.saveAndFlush(review);

        // 추가: 등록 후 작성자 이름 포함
        savedReview.setUserName(user.getName());

        return savedReview;
    }

    // 18. 도서별 후기 목록 조회 (소프트 삭제된 도서의 후기도 그대로 보여줌)
    public List<Review> getReviewsByBook(Long bookId) {
        if (!bookRepository.existsById(bookId)) {
            throw new CustomException(ErrorCode.BOOK_NOT_FOUND);
        }

        List<Review> reviews = reviewRepository
                .findByBookIdOrderByCreatedAtDesc(bookId);

        // 추가: 각 후기의 작성자 이름 설정
        for (Review review : reviews) {
            setReviewUserName(review);
        }

        return reviews;
    }

    // 20. 후기 수정 (작성자 또는 ADMIN)
    @Transactional
    public Review updateReview(
            Long reviewId, Long userId, String content) {

        User user = findUser(userId);
        Review review = findReview(reviewId);

        requireAuthorOrAdmin(user, review);

        validateContent(content);

        review.update(content);

        reviewRepository.flush();

        // 추가: 수정 후 작성자 이름 포함
        setReviewUserName(review);

        return review;
    }

    // 21. 후기 삭제 (작성자 또는 ADMIN)
    @Transactional
    public void deleteReview(Long reviewId, Long userId) {

        User user = findUser(userId);
        Review review = findReview(reviewId);

        requireAuthorOrAdmin(user, review);

        reviewRepository.delete(review);
    }

    // 추가: 작성자 이름 조회
    private void setReviewUserName(Review review) {

        String userName = userRepository.findById(review.getUserId())
                .map(User::getName)
                .orElse(null);

        review.setUserName(userName);
    }

    // 삭제되지 않은 도서인지 확인
    private void requireBook(Long bookId) {
        if (!bookRepository.existsByIdAndDeletedAtIsNull(bookId)) {
            throw new CustomException(ErrorCode.BOOK_NOT_FOUND);
        }
    }

    // 작성자 본인 또는 관리자만 허용
    private void requireAuthorOrAdmin(User user, Review review) {
        boolean isAdmin = user.getRole() == Role.ADMIN;
        boolean isAuthor = review.getUserId().equals(user.getId());

        if (!isAuthor && !isAdmin) {
            throw new CustomException(ErrorCode.REVIEW_FORBIDDEN);
        }
    }

    // 공통 후기 조회
    private Review findReview(Long reviewId) {
        return reviewRepository.findById(reviewId)
                .orElseThrow(() -> new CustomException(ErrorCode.REVIEW_NOT_FOUND));
    }

    // 사용자 조회
    private User findUser(Long userId) {
        if (userId == null || userId <= 0) {
            throw new CustomException(ErrorCode.INVALID_ID);
        }

        return userRepository.findById(userId)
                .filter(user -> !user.isDeleted())
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));
    }

    // 후기 내용 검증
    private void validateContent(String content) {
        if (content == null || content.isBlank()) {
            throw new CustomException(ErrorCode.REVIEW_CONTENT_REQUIRED);
        }

        if (content.length() > MAX_CONTENT_LENGTH) {
            throw new CustomException(ErrorCode.REVIEW_CONTENT_TOO_LONG);
        }
    }
}
