package com.aivle.library_backend.service;

import com.aivle.library_backend.domain.Book;
import com.aivle.library_backend.domain.Like;
import com.aivle.library_backend.domain.User;
import com.aivle.library_backend.repository.BookRepository;
import com.aivle.library_backend.repository.LikeRepository;
import com.aivle.library_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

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
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "도서를 찾을 수 없습니다. id=" + bookId
                ));

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "회원을 찾을 수 없습니다. id=" + userId
                ));

        if (likeRepository.existsByUserIdAndBookId(userId, bookId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "이미 좋아요를 누른 도서입니다."
            );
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
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "좋아요 내역을 찾을 수 없습니다."
                ));

        likeRepository.delete(like);
    }
}