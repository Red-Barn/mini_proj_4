package com.aivle.library_backend.service;

import com.aivle.library_backend.domain.Book;
import com.aivle.library_backend.domain.Rental;
import com.aivle.library_backend.domain.Role;
import com.aivle.library_backend.dto.rental.BookSummary;
import com.aivle.library_backend.dto.rental.RentalResponse;
import com.aivle.library_backend.exception.CustomException;
import com.aivle.library_backend.repository.BookRepository;
import com.aivle.library_backend.repository.RentalRepository;
import com.aivle.library_backend.security.LoginUser;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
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
        // 도서가 있으면 현재 정보, 삭제됐으면 대여 당시 저장한 정보로 표시
        return rentals.stream()
                .map(r -> RentalResponse.from(r,
                        summaries.getOrDefault(r.getBookId(), BookSummary.from(r)), now)).toList();
    }
    
    //대여
    @Transactional
    public RentalResponse rent(LoginUser loginUser, long bookId) {
        Long userId = requireUser(loginUser);
        // 사용자 행을 잠가 같은 사용자의 동시 대여 요청을 한 건씩 처리 (트랜잭션 끝나면 해제)
        repository.lockUser(userId)
                .orElseThrow(() -> new CustomException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다"));
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new CustomException(HttpStatus.NOT_FOUND, "도서를 찾을 수 없습니다"));
        if (repository.existsByBookIdAndReturnedAtIsNull(bookId))
            throw new CustomException(HttpStatus.CONFLICT, "이미 대여 중인 도서입니다");
        if (repository.countByUserIdAndReturnedAtIsNull(userId) >= MAX_ACTIVE_RENTALS)
            throw new CustomException(HttpStatus.CONFLICT,
                    "대여는 최대 " + MAX_ACTIVE_RENTALS + "권까지 가능합니다 반납 후 다시 시도해 주세요");
        Instant now = Instant.now();
        Rental saved;
        try {
            // 바로 INSERT해서 다른 사용자와 동시에 같은 도서를 빌린 경우 UNIQUE 위반을 여기서 확인
            saved = repository.saveAndFlush(new Rental(userId, book, now));
        } catch (DataIntegrityViolationException e) {
            throw new CustomException(HttpStatus.CONFLICT, "이미 대여 중인 도서입니다");
        }
        return RentalResponse.from(saved, BookSummary.from(book), now);
    }

    //반납
    @Transactional
    public RentalResponse returnBook(LoginUser loginUser, long rentalId) {
        Long userId = requireUser(loginUser);
        Rental rental = repository.findById(rentalId)
                .orElseThrow(() -> new CustomException(HttpStatus.NOT_FOUND, "대여 기록을 찾을 수 없습니다"));
        if (!rental.getUserId().equals(userId))
            throw new CustomException(HttpStatus.FORBIDDEN, "본인이 대여한 도서만 반납할 수 있습니다");
        if (rental.isReturned())
            throw new CustomException(HttpStatus.CONFLICT, "이미 반납한 도서입니다");
        Instant now = Instant.now();
        rental.returnBook(now);
        // 도서가 있으면 현재 정보, 삭제됐으면 대여 당시 저장한 정보로 표시
        BookSummary book = bookRepository.findById(rental.getBookId())
                .map(BookSummary::from)
                .orElseGet(() -> BookSummary.from(rental));
        return RentalResponse.from(rental, book, now);
    }

    // 로그인은 SecurityConfig가 확인(비로그인 401), 여기서는 USER 권한만 확인 (ADMIN은 대여 불가)
    private Long requireUser(LoginUser loginUser) {
        if (loginUser == null)
            throw new CustomException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다");
        if (loginUser.role() != Role.USER)
            throw new CustomException(HttpStatus.FORBIDDEN, "사용자 권한이 필요합니다");
        return loginUser.id();
    }

}
