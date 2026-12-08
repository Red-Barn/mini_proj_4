package com.aivle.library_backend.service;

import com.aivle.library_backend.domain.Favorite;
import com.aivle.library_backend.repository.FavoriteRepository;


import com.aivle.library_backend.exception.CustomException;
import com.aivle.library_backend.exception.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class FavoriteService {
    private final FavoriteRepository favoriteRepository;

    public FavoriteService(FavoriteRepository favoriteRepository) {
        this.favoriteRepository = favoriteRepository;
    }

    public List<Favorite> getMyFavorites(Long userId) {
        validateId(userId);
        return favoriteRepository.findAllByUserIdOrderByCreatedAtDescIdDesc(userId);
    }

    @Transactional
    public Favorite addFavorite(Long userId, Long bookId) {
        validateId(userId);
        validateId(bookId);
        if (favoriteRepository.countBookById(bookId) == 0)
            throw new CustomException(ErrorCode.BOOK_NOT_FOUND);
        if (favoriteRepository.existsByUserIdAndBookId(userId, bookId))
            throw new CustomException(ErrorCode.FAVORITE_ALREADY_EXISTS);
        return favoriteRepository.saveAndFlush(new Favorite(userId, bookId));
    }

    @Transactional
    public void removeFavorite(Long userId, Long bookId) {
        validateId(userId);
        validateId(bookId);
        favoriteRepository.deleteByUserIdAndBookId(userId, bookId);
    }

    private void validateId(Long id) {
        if (id == null || id <= 0)
            throw new CustomException(ErrorCode.INVALID_ID);
    }
}
