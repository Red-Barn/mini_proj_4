package com.aivle.library_backend.repository;

import com.aivle.library_backend.domain.Book;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BookRepository extends JpaRepository<Book, Long> {

    // 10. 도서 중복 검사: 삭제된 책은 제외 (같은 책을 다시 등록할 수 있도록)
    boolean existsByTitleAndContentAndDeletedAtIsNull(String title, String content);

    // 삭제되지 않은 도서 하나 조회
    Optional<Book> findByIdAndDeletedAtIsNull(Long id);

    // 삭제되지 않은 도서인지 확인
    boolean existsByIdAndDeletedAtIsNull(Long id);

    // 삭제되지 않은 도서 수 (관리자 대시보드)
    long countByDeletedAtIsNull();

    // 5-1. 최신 등록순
    @Query("""
            SELECT b FROM Book b
            WHERE b.deletedAt IS NULL
                AND(:keyword IS NULL OR :keyword = ''
                   OR LOWER(b.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(b.author) LIKE LOWER(CONCAT('%', :keyword, '%')))
            ORDER BY b.createdAt DESC
            """)
    Page<Book> findAllOrderByLatest(@Param("keyword") String keyword, Pageable pageable);

    // 5-2. 최근 수정순
    @Query("""
            SELECT b FROM Book b
            WHERE b.deletedAt IS NULL
                AND(:keyword IS NULL OR :keyword = ''
                   OR LOWER(b.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(b.author) LIKE LOWER(CONCAT('%', :keyword, '%')))
            ORDER BY b.updatedAt DESC
            """)
    Page<Book> findAllOrderByUpdated(@Param("keyword") String keyword, Pageable pageable);

    // 5-3. 제목순 (가나다/ABC 오름차순)
    @Query("""
            SELECT b FROM Book b
            WHERE b.deletedAt IS NULL
                AND(:keyword IS NULL OR :keyword = ''
                   OR LOWER(b.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(b.author) LIKE LOWER(CONCAT('%', :keyword, '%')))
            ORDER BY b.title ASC
            """)
    Page<Book> findAllOrderByTitle(@Param("keyword") String keyword, Pageable pageable);

    // 5-4. 좋아요순 (동점 시 최신 등록순)
    // GROUP BY b는 표지(대용량 LOB)까지 묶어 메모리를 많이 쓰므로 서브쿼리로 좋아요 수를 셈
    @Query( value = """
            SELECT b FROM Book b
            WHERE b.deletedAt IS NULL
                AND(:keyword IS NULL OR :keyword = ''
                   OR LOWER(b.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(b.author) LIKE LOWER(CONCAT('%', :keyword, '%')))
            ORDER BY (SELECT COUNT(l) FROM Like l WHERE l.book = b) DESC, b.createdAt DESC
            """,
            countQuery = """
            SELECT COUNT(b) FROM Book b
            WHERE b.deletedAt IS NULL
                AND(:keyword IS NULL OR :keyword = ''
                   OR LOWER(b.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(b.author) LIKE LOWER(CONCAT('%', :keyword, '%')))
            """)
    Page<Book> findAllOrderByLikes(@Param("keyword") String keyword, Pageable pageable);

    // 5-5. 즐겨찾기한 도서만 (최근 즐겨찾기순)
    @Query(value = """
            SELECT b FROM Book b
            JOIN Favorite f ON f.bookId = b.id
            WHERE f.userId = :userId
              AND b.deletedAt IS NULL
              AND (:keyword IS NULL OR :keyword = ''
                   OR LOWER(b.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(b.author) LIKE LOWER(CONCAT('%', :keyword, '%')))
            ORDER BY f.createdAt DESC
            """,
            countQuery = """
            SELECT COUNT(b) FROM Book b
            JOIN Favorite f ON f.bookId = b.id
            WHERE f.userId = :userId
              AND b.deletedAt IS NULL
              AND (:keyword IS NULL OR :keyword = ''
                   OR LOWER(b.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(b.author) LIKE LOWER(CONCAT('%', :keyword, '%')))
            """)
    Page<Book> findFavorites(@Param("userId") Long userId, @Param("keyword") String keyword, Pageable pageable);
}