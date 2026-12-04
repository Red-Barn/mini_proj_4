package com.aivle.library_backend.dto.rental;

import com.aivle.library_backend.domain.Rental;

import java.time.Instant;

public record RentalResponse(
        Long id,
        Long userId,
        Long bookId,
        BookSummary book,
        Instant rentedAt,
        Instant dueAt,
        Instant returnedAt,
        Status status
) {
    public enum Status { RENTING, OVERDUE, RETURNED }

    public static RentalResponse from(Rental rental, BookSummary book, Instant now) {
        return new RentalResponse(
                rental.getId(),
                rental.getUserId(),
                rental.getBookId(),
                book,
                rental.getRentedAt(),
                rental.getDueAt(),
                rental.getReturnedAt(),
                statusOf(rental, now)
        );
    }

    private static Status statusOf(Rental rental, Instant now) {
        if (rental.isReturned()) return Status.RETURNED;
        return rental.isOverdue(now) ? Status.OVERDUE : Status.RENTING;
    }
}
