package com.aivle.library_backend.service;

import com.aivle.library_backend.domain.Book;
import com.aivle.library_backend.domain.Rental;
import com.aivle.library_backend.domain.User;
import com.aivle.library_backend.dto.admin.AdminRentalResponse;
import com.aivle.library_backend.dto.admin.AdminSummaryResponse;
import com.aivle.library_backend.exception.CustomException;
import com.aivle.library_backend.exception.ErrorCode;
import com.aivle.library_backend.repository.BookRepository;
import com.aivle.library_backend.repository.RentalRepository;
import com.aivle.library_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminService {

    private final BookRepository bookRepository;
    private final RentalRepository rentalRepository;
    private final UserRepository userRepository;

    public AdminSummaryResponse getSummary() {
        Instant now = Instant.now();
        return new AdminSummaryResponse(
                bookRepository.countByDeletedAtIsNull(),  // 소프트 삭제된 도서 제외
                rentalRepository.countByReturnedAtIsNull(),
                rentalRepository.countByReturnedAtIsNullAndDueAtBefore(now),
                userRepository.countByDeletedAtIsNull()
        );
    }

    public List<AdminRentalResponse> getRentals(String status) {
        Instant now = Instant.now();
        String normalized = (status == null) ? "RENTED" : status.toUpperCase();

        List<Rental> rentals = switch (normalized) {
            case "OVERDUE" -> rentalRepository.findAllByReturnedAtIsNullAndDueAtBeforeOrderByDueAtAscIdDesc(now);
            case "RETURNED" -> rentalRepository.findAllByReturnedAtIsNotNullOrderByReturnedAtDescIdDesc();
            case "ALL" -> rentalRepository.findAllByOrderByRentedAtDescIdDesc();
            case "RENTED" -> rentalRepository.findAllByReturnedAtIsNullOrderByRentedAtDescIdDesc();
            default -> throw new CustomException(ErrorCode.INVALID_RENTAL_STATUS);
        };

        Set<Long> userIds = rentals.stream()
                .map(Rental::getUserId)
                .collect(Collectors.toSet());

        Set<Long> bookIds = rentals.stream()
                .map(Rental::getBookId)
                .collect(Collectors.toSet());

        Map<Long, User> userMap = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));

        Map<Long, Book> bookMap = bookRepository.findAllById(bookIds).stream()
                .collect(Collectors.toMap(Book::getId, Function.identity()));

        return rentals.stream()
                .map(rental -> AdminRentalResponse.of(
                        rental,
                        userMap.get(rental.getUserId()),
                        bookMap.get(rental.getBookId()),
                        now
                ))
                .toList();
    }
}