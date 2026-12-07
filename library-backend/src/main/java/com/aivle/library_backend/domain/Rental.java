package com.aivle.library_backend.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Entity
@Getter
@NoArgsConstructor
@Table(name = "rentals",
        // 대여 중인 도서는 active_book_id가 같은 행을 1개만 허용 (동시 대여 차단), 반납 후 null은 여러 개 가능
        uniqueConstraints = @UniqueConstraint(name = "uk_rentals_active_book", columnNames = "active_book_id"),
        indexes = {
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
    @Column(name = "active_book_id") // 대여 중일 때만 book_id, 반납하면 null
    private Long activeBookId;
    // 대여 당시 도서 정보 (도서가 삭제돼도 대여 기록에 보여주기 위해 저장)
    @Column(name = "book_title", nullable = false)
    private String bookTitle;
    @Column(name = "book_author")
    private String bookAuthor;
    @Column(name = "book_cover_image_url")
    private String bookCoverImageUrl;

    public Rental(long userId, Book book, Instant rentedAt) {
        this.userId = userId;
        this.bookId = book.getId();
        this.rentedAt = rentedAt;
        this.dueAt = rentedAt.plus(RENTAL_DAYS, ChronoUnit.DAYS);
        this.activeBookId = book.getId();
        this.bookTitle = book.getTitle();
        this.bookAuthor = book.getAuthor();
        this.bookCoverImageUrl = book.getCoverImageUrl();
    }

    //setter 배제용, 반납 처리(반납 시간 기록 + 대여 중 표시 해제)
    public void returnBook(Instant now) {
        this.returnedAt = now;
        this.activeBookId = null;
    }

    public boolean isReturned() { return returnedAt != null; } //반납 시간 확인

    public boolean isOverdue(Instant now) { return returnedAt == null && dueAt.isBefore(now); } //연체 확인
}
