package com.aivle.library_backend.repository;

import com.aivle.library_backend.domain.Like;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface LikeRepository extends JpaRepository<Like, Long> {

    boolean existsByUserIdAndBookId(Long userId, Long bookId);

    Optional<Like> findByUserIdAndBookId(Long userId, Long bookId);

    long countByBookId(Long bookId);

    void deleteByBookId(Long bookId);
}