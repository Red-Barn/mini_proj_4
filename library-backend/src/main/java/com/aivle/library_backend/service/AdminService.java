package com.aivle.library_backend.service;

import com.aivle.library_backend.domain.Rental;
import com.aivle.library_backend.domain.User;
import com.aivle.library_backend.dto.admin.AdminRentalResponse;
import com.aivle.library_backend.dto.admin.AdminSummaryResponse;
import com.aivle.library_backend.exception.CustomException;
import com.aivle.library_backend.repository.BookRepository;
import com.aivle.library_backend.repository.RentalRepository;
import com.aivle.library_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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
                bookRepository.count(),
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
            default -> rentalRepository.findAllByReturnedAtIsNullOrderByRentedAtDescIdDesc();
        };

        Set<Long> userIds = rentals.stream()
                .map(Rental::getUserId)
                .collect(Collectors.toSet());

        Map<Long, User> userMap = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));

        return rentals.stream()
                .map(rental -> AdminRentalResponse.of(rental, userMap.get(rental.getUserId()), now))
                .toList();
    }

    @Transactional
    public void forceReturn(Long rentalId) {
        Rental rental = rentalRepository.findById(rentalId)
                .orElseThrow(() -> new CustomException(HttpStatus.NOT_FOUND, "대여 기록을 찾을 수 없습니다."));

        if (rental.isReturned()) {
            throw new CustomException(HttpStatus.CONFLICT, "이미 반납 처리된 도서입니다.");
        }

        rental.returnBook(Instant.now());
    }
}