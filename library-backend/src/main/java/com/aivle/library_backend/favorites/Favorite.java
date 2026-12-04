package com.aivle.library_backend.favorites;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "favorites", uniqueConstraints =
        @UniqueConstraint(name = "uk_favorites_user_book", columnNames = {"user_id", "book_id"}),
        indexes = @Index(name = "idx_favorites_user_created", columnList = "user_id,created_at"))
public class Favorite {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "user_id", nullable = false)
    private Long userId;
    @Column(name = "book_id", nullable = false)
    private Long bookId;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Favorite() {}

    Favorite(long userId, long bookId) {
        this.userId = userId;
        this.bookId = bookId;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public Long getBookId() { return bookId; }
    public Instant getCreatedAt() { return createdAt; }
}
