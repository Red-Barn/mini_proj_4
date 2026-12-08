package com.aivle.library_backend.repository;

import com.aivle.library_backend.domain.Favorite;


import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface FavoriteRepository extends JpaRepository<Favorite, Long> {
    List<Favorite> findAllByUserIdOrderByCreatedAtDescIdDesc(Long userId);
    boolean existsByUserIdAndBookId(Long userId, Long bookId);
    long deleteByUserIdAndBookId(Long userId, Long bookId);
    void deleteByUserId(Long userId);
    void deleteByBookId(Long bookId);

    // 팀 BookRepository 완성 전, ERD의 books 테이블로 존재 여부만 확인
    @Query(value = "SELECT COUNT(*) FROM books WHERE id = :bookId AND deleted_at IS NULL", nativeQuery = true)
    long countBookById(@Param("bookId") Long bookId);
}
