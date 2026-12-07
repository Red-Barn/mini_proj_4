
package com.aivle.library_backend.service;

import com.aivle.library_backend.domain.Review;
import com.aivle.library_backend.domain.User;
import com.aivle.library_backend.domain.Role;
import com.aivle.library_backend.repository.ReviewRepository;
import com.aivle.library_backend.repository.UserRepository;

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
    private final UserRepository userRepository;

    public ReviewService(
            ReviewRepository reviewRepository,
            UserRepository userRepository) {
        this.reviewRepository = reviewRepository;
        this.userRepository = userRepository;
    }

    // 19. 후기 등록 (USER)
    @Transactional
    public Review createReview(
            Long bookId, Long userId, String content) {

        User user = findUser(userId);

        if (user.getRole() != Role.USER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "일반 사용자만 후기를 작성할 수 있습니다."
            );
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

    // 18. 도서별 후기 목록 조회
    public List<Review> getReviewsByBook(Long bookId) {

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

        boolean isAdmin = user.getRole() == Role.ADMIN;
        boolean isAuthor = review.getUserId().equals(user.getId());

        if (!isAuthor && !isAdmin) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "후기 수정 권한이 없습니다."
            );
        }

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

        boolean isAdmin = user.getRole() == Role.ADMIN;
        boolean isAuthor = review.getUserId().equals(user.getId());

        if (!isAuthor && !isAdmin) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "후기 삭제 권한이 없습니다."
            );
        }

        reviewRepository.delete(review);
    }

    // 22. 관리자 전체 후기 목록 조회
    public List<Review> getAllReviews(Long userId) {

        User user = findUser(userId);

        if (user.getRole() != Role.ADMIN) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "관리자만 접근할 수 있습니다."
            );
        }

        List<Review> reviews = reviewRepository.findAll(
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        // 추가: 관리자 목록에도 작성자 이름 포함
        for (Review review : reviews) {
            setReviewUserName(review);
        }

        return reviews;
    }

    // 추가: 작성자 이름 조회
    private void setReviewUserName(Review review) {

        String userName = userRepository.findById(review.getUserId())
                .map(User::getName)
                .orElse(null);

        review.setUserName(userName);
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

    // 사용자 조회
    private User findUser(Long userId) {

        if (userId == null || userId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "올바른 사용자 ID가 필요합니다."
            );
        }

        return userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "존재하지 않는 사용자입니다."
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
