package com.aivle.library_backend.service;

import com.aivle.library_backend.domain.Book;
import com.aivle.library_backend.domain.Rental;
import com.aivle.library_backend.domain.Role;
import com.aivle.library_backend.domain.User;
import com.aivle.library_backend.dto.rental.RentalResponse;
import com.aivle.library_backend.repository.BookRepository;
import com.aivle.library_backend.repository.RentalRepository;
import com.aivle.library_backend.security.LoginUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.server.ResponseStatusException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RentalServiceTest {
    private final RentalRepository repository = mock(RentalRepository.class);
    private final BookRepository books = mock(BookRepository.class);
    private final RentalService service = new RentalService(repository, books);

    // 로그인 사용자 (세션에서 꺼낸 값 대신 직접 생성)
    private static final LoginUser USER1 = new LoginUser(1L, "u1@a.com", Role.USER);
    private static final LoginUser ADMIN = new LoginUser(9L, "admin@a.com", Role.ADMIN);

    @BeforeEach void lockableUsers() {
        User user = User.builder().email("u1@a.com").password("1234").name("이름").role(Role.USER).build();
        when(repository.lockUser(1L)).thenReturn(Optional.of(user));
    }

    private int statusOf(Runnable call) {
        return assertThrows(ResponseStatusException.class, call::run).getStatusCode().value();
    }

    @Test void missingBookCannotBeRented() {
        when(books.existsById(10L)).thenReturn(false);
        assertEquals(404, statusOf(() -> service.rent(USER1, 10)));
        verify(repository, never()).saveAndFlush(any());
    }

    @Test void rentedBookCannotBeRentedAgain() {
        when(books.existsById(10L)).thenReturn(true);
        when(repository.existsByBookIdAndReturnedAtIsNull(10L)).thenReturn(true);
        assertEquals(409, statusOf(() -> service.rent(USER1, 10)));
        verify(repository, never()).saveAndFlush(any());
    }

    @Test void cannotRentOverLimit() {
        when(books.existsById(10L)).thenReturn(true);
        when(repository.countByUserIdAndReturnedAtIsNull(1L))
                .thenReturn((long) RentalService.MAX_ACTIVE_RENTALS);
        assertEquals(409, statusOf(() -> service.rent(USER1, 10)));
        verify(repository, never()).saveAndFlush(any());
    }

    @Test void rentSetsDueDateAfterRentalDays() {
        when(books.existsById(10L)).thenReturn(true);
        when(repository.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
        RentalResponse result = service.rent(USER1, 10);
        assertEquals(10L, result.bookId());
        assertNull(result.returnedAt());
        assertEquals(RentalResponse.Status.RENTING, result.status());
        assertEquals(Duration.ofDays(Rental.RENTAL_DAYS), Duration.between(result.rentedAt(), result.dueAt()));
    }

    @Test void cannotReturnOthersRental() {
        Rental rental = new Rental(2, 10, Instant.now());
        when(repository.findById(5L)).thenReturn(Optional.of(rental));
        assertEquals(403, statusOf(() -> service.returnBook(USER1, 5)));
        assertFalse(rental.isReturned());
    }

    @Test void cannotReturnTwice() {
        Rental rental = new Rental(1, 10, Instant.now());
        rental.returnBook(Instant.now());
        when(repository.findById(5L)).thenReturn(Optional.of(rental));
        assertEquals(409, statusOf(() -> service.returnBook(USER1, 5)));
    }

    @Test void missingRentalCannotBeReturned() {
        when(repository.findById(5L)).thenReturn(Optional.empty());
        assertEquals(404, statusOf(() -> service.returnBook(USER1, 5)));
    }

    @Test void returnSetsReturnedAt() {
        Rental rental = new Rental(1, 10, Instant.now());
        when(repository.findById(5L)).thenReturn(Optional.of(rental));
        RentalResponse result = service.returnBook(USER1, 5);
        assertNotNull(result.returnedAt());
        assertEquals(RentalResponse.Status.RETURNED, result.status());
    }

    @Test void listsCurrentUsersRentalsWithStatus() {
        Instant longAgo = Instant.now().minus(Duration.ofDays(Rental.RENTAL_DAYS + 1));
        when(repository.findAllByUserIdOrderByRentedAtDescIdDesc(1L))
                .thenReturn(List.of(new Rental(1, 10, Instant.now()), new Rental(1, 20, longAgo)));
        when(books.findAllById(Set.of(10L, 20L))).thenReturn(List.of(
                Book.builder().id(10L).title("도서1").author("저자").build(),
                Book.builder().id(20L).title("도서2").author("저자").build()));
        var result = service.list(USER1);
        assertEquals(2, result.size());
        assertEquals(RentalResponse.Status.RENTING, result.get(0).status());
        assertEquals(RentalResponse.Status.OVERDUE, result.get(1).status());
        assertEquals("도서1", result.get(0).book().title());
        verify(books).findAllById(Set.of(10L, 20L));
    }



    @Test void adminCannotRent() {
        assertEquals(403, statusOf(() -> service.rent(ADMIN, 10)));
        verify(repository, never()).saveAndFlush(any());
    }

    @Test void notLoggedInIsUnauthorized() {
        assertEquals(401, statusOf(() -> service.rent(null, 10)));
        assertEquals(401, statusOf(() -> service.list(null)));
        verify(repository, never()).saveAndFlush(any());
    }

    @Test void adminCannotSeeOrReturnRentals() {
        assertEquals(403, statusOf(() -> service.list(ADMIN)));
        assertEquals(403, statusOf(() -> service.returnBook(ADMIN, 5)));
    }

    @Test void rentLocksUserBeforeCheckingLimit() {
        when(books.existsById(10L)).thenReturn(true);
        when(repository.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
        service.rent(USER1, 10);
        var order = inOrder(repository);
        order.verify(repository).lockUser(1L);
        order.verify(repository).countByUserIdAndReturnedAtIsNull(1L);
        order.verify(repository).saveAndFlush(any());
    }

    @Test void deletedUserCannotRent() {
        when(repository.lockUser(1L)).thenReturn(Optional.empty());
        assertEquals(401, statusOf(() -> service.rent(USER1, 10)));
        verify(repository, never()).saveAndFlush(any());
    }

    @Test void concurrentRentOfSameBookIsConflict() {
        // 확인은 통과했지만 저장 순간 다른 사용자가 먼저 대여 → UNIQUE 위반
        when(books.existsById(10L)).thenReturn(true);
        when(repository.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("uk_rentals_active_book"));
        assertEquals(409, statusOf(() -> service.rent(USER1, 10)));
    }

    @Test void returnClearsActiveBook() {
        Rental rental = new Rental(1, 10, Instant.now());
        assertEquals(10L, rental.getActiveBookId());
        rental.returnBook(Instant.now());
        assertNull(rental.getActiveBookId());
    }
}
