package com.aivle.library_backend.service;

import com.aivle.library_backend.domain.Book;
import com.aivle.library_backend.domain.Rental;
import com.aivle.library_backend.domain.Role;
import com.aivle.library_backend.dto.rental.BookSummary;
import com.aivle.library_backend.dto.rental.RentalResponse;
import com.aivle.library_backend.exception.CustomException;
import com.aivle.library_backend.exception.ErrorCode;
import com.aivle.library_backend.repository.BookRepository;
import com.aivle.library_backend.repository.RentalRepository;
import com.aivle.library_backend.security.LoginUser;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RentalService {
    public static final int MAX_ACTIVE_RENTALS = 3;

    private final RentalRepository repository;
    private final BookRepository bookRepository;

    //목록조회
    public List<RentalResponse> list(LoginUser loginUser) {
        Long userId = requireUser(loginUser);
        // 대여 기록을 최신순으로 조회
        var rentals = repository.findAllByUserIdOrderByRentedAtDescIdDesc(userId);
        if (rentals.isEmpty()) return List.of();

        Map<Long, BookSummary> summaries = bookRepository.findAllById(
                        rentals.stream().map(Rental::getBookId).collect(Collectors.toSet()))
                .stream().map(BookSummary::from)
                .collect(Collectors.toMap(BookSummary::id, Function.identity()));
        Instant now = Instant.now();
        // 도서의 현재 정보로 표시
        return rentals.stream()
                .map(r -> RentalResponse.from(r,
                        summaries.get(r.getBookId()), now))
                .toList();
    }
    
    //대여
    @Transactional
    public RentalResponse rent(LoginUser loginUser, long bookId) {
        Long userId = requireUser(loginUser);
        // 사용자 행을 잠가 같은 사용자의 동시 대여 요청을 한 건씩 처리 (트랜잭션 끝나면 해제)
        repository.lockUser(userId)
                .orElseThrow(() -> new CustomException(ErrorCode.UNAUTHORIZED));
        Book book = bookRepository.findByIdAndDeletedAtIsNull(bookId)
                .orElseThrow(() -> new CustomException(ErrorCode.BOOK_NOT_FOUND));
        if (repository.existsByBookIdAndReturnedAtIsNull(bookId))
            throw new CustomException(ErrorCode.BOOK_ALREADY_RENTED);
        if (repository.countByUserIdAndReturnedAtIsNull(userId) >= MAX_ACTIVE_RENTALS)
            throw new CustomException(ErrorCode.RENTAL_LIMIT_EXCEEDED,
                    "대여는 최대 " + MAX_ACTIVE_RENTALS + "권까지 가능합니다. 반납 후 다시 시도해 주세요.");
        Instant now = Instant.now();
        Rental saved;
        try {
            // 바로 INSERT해서 다른 사용자와 동시에 같은 도서를 빌린 경우 UNIQUE 위반을 여기서 확인
            saved = repository.saveAndFlush(new Rental(userId, book, now));
        } catch (DataIntegrityViolationException e) {
            throw new CustomException(ErrorCode.BOOK_ALREADY_RENTED);
        }
        return RentalResponse.from(saved, BookSummary.from(book), now);
    }

    //반납
    @Transactional
    public RentalResponse returnBook(LoginUser loginUser, long rentalId) {
        Long userId = requireUser(loginUser);
        Rental rental = repository.findById(rentalId)
                .orElseThrow(() -> new CustomException(ErrorCode.RENTAL_NOT_FOUND));
        if (!rental.getUserId().equals(userId))
            throw new CustomException(ErrorCode.RENTAL_NOT_OWNER);
        if (rental.isReturned())
            throw new CustomException(ErrorCode.RENTAL_ALREADY_RETURNED);
        Instant now = Instant.now();
        rental.returnBook(now);
        // 도서의 현재 정보로 표시
        BookSummary book = bookRepository.findById(rental.getBookId())
                .map(BookSummary::from)
                .orElse(null);
        return RentalResponse.from(rental, book, now);
    }

    // 로그인은 SecurityConfig가 확인(비로그인 401), 여기서는 USER 권한만 확인 (ADMIN은 대여 불가)
    private Long requireUser(LoginUser loginUser) {
        if (loginUser == null)
            throw new CustomException(ErrorCode.UNAUTHORIZED);
        if (loginUser.role() != Role.USER)
            throw new CustomException(ErrorCode.USER_ROLE_REQUIRED);
        return loginUser.id();
    }

}
