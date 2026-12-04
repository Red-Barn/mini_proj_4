package com.aivle.library_backend.favorites;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Profile("favorites")
@Transactional(readOnly = true)
public class FavoriteService {
    private final FavoriteRepository repository;
    private final FavoriteBookLookup books;

    public FavoriteService(FavoriteRepository repository, FavoriteBookLookup books) {
        this.repository = repository;
        this.books = books;
    }

    public List<FavoriteResponse> list(long userId) {
        requirePositive(userId);
        var favorites = repository.findAllByUserIdOrderByCreatedAtDescIdDesc(userId);
        if (favorites.isEmpty()) return List.of();
        Map<Long, FavoriteBookLookup.BookSummary> summaries = books.findAllByIds(
                favorites.stream().map(Favorite::getBookId).collect(Collectors.toSet()));
        // 통합 시 도서 삭제 CASCADE 적용, 그 전의 삭제 도서는 목록에서 제외
        return favorites.stream().filter(f -> summaries.containsKey(f.getBookId()))
                .map(f -> FavoriteResponse.of(f, summaries.get(f.getBookId()))).toList();
    }

    @Transactional
    public FavoriteResponse add(long userId, long bookId) {
        requirePositive(userId);
        requirePositive(bookId);
        if (!books.exists(bookId))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "도서를 찾을 수 없습니다");
        if (repository.existsByUserIdAndBookId(userId, bookId))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 즐겨찾기에 추가한 도서입니다");
        Favorite saved = repository.saveAndFlush(new Favorite(userId, bookId));
        return FavoriteResponse.of(saved, null);
    }

    @Transactional
    public void remove(long userId, long bookId) {
        requirePositive(userId);
        requirePositive(bookId);
        repository.deleteByUserIdAndBookId(userId, bookId);
    }

    private void requirePositive(long id) {
        if (id <= 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "올바른 ID가 필요합니다");
    }
}
