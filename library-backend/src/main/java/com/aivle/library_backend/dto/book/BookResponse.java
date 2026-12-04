package com.aivle.library_backend.dto.book;

import com.aivle.library_backend.domain.Book;

import java.time.LocalDateTime;

public record BookResponse(
        Long id,
        String title,
        String author,
        String content,
        String coverImageUrl,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static BookResponse from(Book book) {
        return new BookResponse(
                book.getId(),
                book.getTitle(),
                book.getAuthor(),
                book.getContent(),
                book.getCoverImageUrl(),
                book.getCreatedAt(),
                book.getUpdatedAt()
        );
    }
}