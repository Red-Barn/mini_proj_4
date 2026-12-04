package com.aivle.library_backend.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Entity
@Getter
@NoArgsConstructor
@Table(name = "rentals", indexes = {
        @Index(name = "idx_rentals_book_returned", columnList = "book_id,returned_at"), //빠르게 조회
        @Index(name = "idx_rentals_user_rented", columnList = "user_id,rented_at")})
public class Rental {
    public static final int RENTAL_DAYS = 14;

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "user_id", nullable = false)
    private Long userId;
    @Column(name = "book_id", nullable = false)
    private Long bookId;
    @Column(name = "rented_at", nullable = false, updatable = false) //대여 시각
    private Instant rentedAt;
    @Column(name = "due_at", nullable = false, updatable = false) //반납 기한
    private Instant dueAt;
    @Column(name = "returned_at") // 반납 시간, null이면 대여 중
    private Instant returnedAt;

    public Rental(long userId, long bookId, Instant rentedAt) {
        this.userId = userId;
        this.bookId = bookId;
        this.rentedAt = rentedAt;
        this.dueAt = rentedAt.plus(RENTAL_DAYS, ChronoUnit.DAYS);
    }

    //setter 배제용
    public void returnBook(Instant now) { this.returnedAt = now; } //반납 처리(반납 시간 기록)

    public boolean isReturned() { return returnedAt != null; } //반납 시간 확인

    public boolean isOverdue(Instant now) { return returnedAt == null && dueAt.isBefore(now); } //연체 확인
}
