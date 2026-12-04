package com.aivle.library_backend.favorites;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface FavoriteRepository extends JpaRepository<Favorite, Long> {
    List<Favorite> findAllByUserIdOrderByCreatedAtDescIdDesc(Long userId);
    boolean existsByUserIdAndBookId(Long userId, Long bookId);
    long deleteByUserIdAndBookId(Long userId, Long bookId);
}
