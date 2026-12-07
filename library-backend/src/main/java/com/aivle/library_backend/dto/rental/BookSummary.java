package com.aivle.library_backend.dto.rental;

import com.aivle.library_backend.domain.Book;
import com.aivle.library_backend.domain.Rental;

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

    // 도서가 삭제된 경우 대여 당시 저장해 둔 정보로 생성
    public static BookSummary from(Rental rental) {
        return new BookSummary(
                rental.getBookId(),
                rental.getBookTitle(),
                rental.getBookAuthor(),
                rental.getBookCoverImageUrl()
        );
    }
}
