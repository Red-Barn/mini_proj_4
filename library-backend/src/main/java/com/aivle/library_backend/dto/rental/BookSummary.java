package com.aivle.library_backend.dto.rental;

import com.aivle.library_backend.domain.Book;

// 대여 목록에 보여줄 도서 요약
public record BookSummary(
        Long id,
        String title,
        String author,
        String coverImageUrl
) {
    public static BookSummary from(Book book) {
        return new BookSummary(
                book.getId(),
                book.getTitle(),
                book.getAuthor(),
                book.getCoverImageUrl()
        );
    }
}
