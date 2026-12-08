package com.aivle.library_backend.service;

import com.aivle.library_backend.domain.Book;
import com.aivle.library_backend.domain.Like;
import com.aivle.library_backend.domain.User;
import com.aivle.library_backend.repository.BookRepository;
import com.aivle.library_backend.repository.LikeRepository;
import com.aivle.library_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import com.aivle.library_backend.exception.CustomException;
import com.aivle.library_backend.exception.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LikeService {

    private final LikeRepository likeRepository;
    private final BookRepository bookRepository;
    private final UserRepository userRepository;

    // 13. 좋아요 등록
    @Transactional
    public void addLike(Long bookId, Long userId) {
        Book book = bookRepository.findByIdAndDeletedAtIsNull(bookId)
                .orElseThrow(() -> new CustomException(ErrorCode.BOOK_NOT_FOUND));

        User user = userRepository.findById(userId)
                .filter(u -> !u.isDeleted())
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

        if (likeRepository.existsByUserIdAndBookId(userId, bookId)) {
            throw new CustomException(ErrorCode.LIKE_ALREADY_EXISTS);
        }

        Like like = Like.builder()
                .book(book)
                .user(user)
                .build();

        likeRepository.save(like);
    }

    // 14. 좋아요 취소
    @Transactional
    public void removeLike(Long bookId, Long userId) {
        Like like = likeRepository.findByUserIdAndBookId(userId, bookId)
                .orElseThrow(() -> new CustomException(ErrorCode.LIKE_NOT_FOUND));

        likeRepository.delete(like);
    }
}