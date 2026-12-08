package com.aivle.library_backend.dto.admin;

import com.aivle.library_backend.domain.Book;
import com.aivle.library_backend.domain.Rental;
import com.aivle.library_backend.domain.User;

import java.time.Instant;

public record AdminRentalResponse(
        Long rentalId,
        Long bookId,
        String bookTitle,
        String bookAuthor,
        Long userId,
        String userName,
        String userEmail,
        boolean userDeleted,
        Instant rentedAt,
        Instant dueAt,
        Instant returnedAt,
        boolean overdue
) {
    public static AdminRentalResponse of(Rental rental, Book book, User user, Instant now) {
        String bookTitle = (book != null) ? book.getTitle() : "알 수 없는 도서";
        String bookAuthor = (book != null) ? book.getAuthor() : "-";
        String userName = (user != null) ? user.getName() : "알 수 없음";
        String userEmail = (user != null) ? user.getEmail() : "-";
        boolean userDeleted = (user != null) && user.isDeleted();

        return new AdminRentalResponse(
                rental.getId(),
                rental.getBookId(),
                bookTitle,
                bookAuthor,
                rental.getUserId(),
                userName,
                userEmail,
                userDeleted,
                rental.getRentedAt(),
                rental.getDueAt(),
                rental.getReturnedAt(),
                rental.isOverdue(now)
        );
    }
}