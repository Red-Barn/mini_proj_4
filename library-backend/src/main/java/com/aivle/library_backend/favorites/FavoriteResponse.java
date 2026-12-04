package com.aivle.library_backend.favorites;

import java.time.Instant;

public record FavoriteResponse(Long id, Long bookId,
        FavoriteBookLookup.BookSummary book, Instant createdAt) {
    static FavoriteResponse of(Favorite favorite, FavoriteBookLookup.BookSummary book) {
        return new FavoriteResponse(favorite.getId(), favorite.getBookId(), book,
                favorite.getCreatedAt());
    }
}
