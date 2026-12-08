package com.aivle.library_backend.dto.book;

import com.aivle.library_backend.domain.Book;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record BookResponse(
        Long id,
        String title,
        String author,
        String content,
        String coverImageUrl,
        long likeCount,
        Boolean liked,
        Boolean rentable,
        boolean deleted,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    // 목록 조회, 등록, 수정 응답용 (liked 제외)
    public static BookResponse from(Book book, long likeCount) {
        return new BookResponse(
                book.getId(),
                book.getTitle(),
                book.getAuthor(),
                book.getContent(),
                book.getCoverImageUrl(),
                likeCount,
                null,
                null,
                book.isDeleted(),
                book.getCreatedAt(),
                book.getUpdatedAt()
        );
    }

    // 목록 조회 응답용 (liked 포함)
    public static BookResponse from(Book book, long likeCount, boolean liked) {
        return new BookResponse(
                book.getId(),
                book.getTitle(),
                book.getAuthor(),
                book.getContent(),
                book.getCoverImageUrl(),
                likeCount,
                liked,
                null,
                book.isDeleted(),
                book.getCreatedAt(),
                book.getUpdatedAt()
        );
    }

    // 상세 조회 응답용 (liked, 대여 가능 여부 rentable 포함)
    public static BookResponse from(Book book, long likeCount, boolean liked, boolean rentable) {
        return new BookResponse(
                book.getId(),
                book.getTitle(),
                book.getAuthor(),
                book.getContent(),
                book.getCoverImageUrl(),
                likeCount,
                liked,
                rentable,
                book.isDeleted(),
                book.getCreatedAt(),
                book.getUpdatedAt()
        );
    }
}