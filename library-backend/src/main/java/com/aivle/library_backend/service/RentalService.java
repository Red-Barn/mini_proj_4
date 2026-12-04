package com.aivle.library_backend.service;

import com.aivle.library_backend.domain.Book;
import com.aivle.library_backend.domain.Rental;
import com.aivle.library_backend.domain.Role;
import com.aivle.library_backend.repository.BookRepository;
import com.aivle.library_backend.repository.RentalRepository;
import com.aivle.library_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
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

    //응답용
    public record BookSummary(Long id, String title, String author, String coverImageUrl) {
        static BookSummary of(Book book) {
            return new BookSummary(book.getId(), book.getTitle(), book.getAuthor(), book.getCoverImageUrl());
        }
    }

    public record RentalResponse(Long id, Long userId, Long bookId, BookSummary book,
            Instant rentedAt, Instant dueAt, Instant returnedAt, Status status) {

        public enum Status { RENTING, OVERDUE, RETURNED }

        static RentalResponse of(Rental rental, BookSummary book, Instant now) {
            return new RentalResponse(rental.getId(), rental.getUserId(), rental.getBookId(), book,
                    rental.getRentedAt(), rental.getDueAt(), rental.getReturnedAt(), statusOf(rental, now));
        }

        private static Status statusOf(Rental rental, Instant now) {
            if (rental.isReturned()) return Status.RETURNED;
            return rental.isOverdue(now) ? Status.OVERDUE : Status.RENTING;
        }
    }

    private final RentalRepository repository;
    private final BookRepository bookRepository;
    private final UserRepository userRepository;

    //목록조회
    public List<RentalResponse> list(Long userId) {
        requireUser(userId);
        // 대여 기록을 최신순으로 조회
        var rentals = repository.findAllByUserIdOrderByRentedAtDescIdDesc(userId);
        if (rentals.isEmpty()) return List.of();

        Map<Long, BookSummary> summaries = bookRepository.findAllById(
                        rentals.stream().map(Rental::getBookId).collect(Collectors.toSet()))
                .stream().map(BookSummary::of)
                .collect(Collectors.toMap(BookSummary::id, Function.identity()));
        Instant now = Instant.now();
        return rentals.stream().filter(r -> summaries.containsKey(r.getBookId()))
                .map(r -> RentalResponse.of(r, summaries.get(r.getBookId()), now)).toList();
    }
    
    //대여
    @Transactional
    public RentalResponse rent(Long userId, long bookId) {
        requireUser(userId);
        if (!bookRepository.existsById(bookId))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "도서를 찾을 수 없습니다");
        if (repository.existsByBookIdAndReturnedAtIsNull(bookId))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 대여 중인 도서입니다");
        if (repository.countByUserIdAndReturnedAtIsNull(userId) >= MAX_ACTIVE_RENTALS)
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "대여는 최대 " + MAX_ACTIVE_RENTALS + "권까지 가능합니다 반납 후 다시 시도해 주세요");
        Instant now = Instant.now();
        Rental saved = repository.save(new Rental(userId, bookId, now));
        return RentalResponse.of(saved, null, now);
    }

    //반납
    @Transactional
    public RentalResponse returnBook(Long userId, long rentalId) {
        requireUser(userId);
        Rental rental = repository.findById(rentalId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "대여 기록을 찾을 수 없습니다"));
        if (!rental.getUserId().equals(userId))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "본인이 대여한 도서만 반납할 수 있습니다");
        if (rental.isReturned())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 반납한 도서입니다");
        Instant now = Instant.now();
        rental.returnBook(now);
        return RentalResponse.of(rental, null, now);
    }

    //로그인 임시 구현에 맞춘 코드 추후 제거 할듯?
    private void requireUser(Long userId) {
        if (userId == null)
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다");
        var user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다"));
        if (user.getRole() != Role.USER)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "사용자 권한이 필요합니다");
    }

}
