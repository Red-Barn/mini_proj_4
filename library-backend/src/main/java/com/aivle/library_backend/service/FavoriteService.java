package com.aivle.library_backend.service;

import com.aivle.library_backend.domain.Favorite;
import com.aivle.library_backend.repository.FavoriteRepository;


import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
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
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "도서를 찾을 수 없습니다");
        if (favoriteRepository.existsByUserIdAndBookId(userId, bookId))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 즐겨찾기에 추가한 도서입니다");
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
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "올바른 ID가 필요합니다");
    }
}
