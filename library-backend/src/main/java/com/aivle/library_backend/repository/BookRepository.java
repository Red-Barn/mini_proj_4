package com.aivle.library_backend.repository;

import com.aivle.library_backend.domain.Book;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface BookRepository extends JpaRepository<Book, Long> {

    // 10. 도서 중복 검사
    boolean existsByTitleAndContent(String title, String content);

    // 5-1. 최신 등록순
    @Query("""
            SELECT b FROM Book b
            WHERE (:keyword IS NULL OR :keyword = ''
                   OR LOWER(b.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(b.author) LIKE LOWER(CONCAT('%', :keyword, '%')))
            ORDER BY b.createdAt DESC
            """)
    Page<Book> findAllOrderByLatest(@Param("keyword") String keyword, Pageable pageable);

    // 5-2. 최근 수정순
    @Query("""
            SELECT b FROM Book b
            WHERE (:keyword IS NULL OR :keyword = ''
                   OR LOWER(b.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(b.author) LIKE LOWER(CONCAT('%', :keyword, '%')))
            ORDER BY b.updatedAt DESC
            """)
    Page<Book> findAllOrderByUpdated(@Param("keyword") String keyword, Pageable pageable);

    // 5-3. 제목순 (가나다/ABC 오름차순)
    @Query("""
            SELECT b FROM Book b
            WHERE (:keyword IS NULL OR :keyword = ''
                   OR LOWER(b.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(b.author) LIKE LOWER(CONCAT('%', :keyword, '%')))
            ORDER BY b.title ASC
            """)
    Page<Book> findAllOrderByTitle(@Param("keyword") String keyword, Pageable pageable);

    // 5-4. 좋아요순 (동점 시 최신 등록순)
    @Query( value = """
            SELECT b FROM Book b
            LEFT JOIN Like l ON l.book = b
            WHERE (:keyword IS NULL OR :keyword = ''
                   OR LOWER(b.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(b.author) LIKE LOWER(CONCAT('%', :keyword, '%')))
            GROUP BY b
            ORDER BY COUNT(l.id) DESC, b.createdAt DESC
            """,
            countQuery = """
            SELECT COUNT(b) FROM Book b
            WHERE (:keyword IS NULL OR :keyword = ''
                   OR LOWER(b.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(b.author) LIKE LOWER(CONCAT('%', :keyword, '%')))
            """)
    Page<Book> findAllOrderByLikes(@Param("keyword") String keyword, Pageable pageable);

    // 5-5. 즐겨찾기한 도서만 (최근 즐겨찾기순)
    @Query(value = """
            SELECT b FROM Book b
            JOIN Favorite f ON f.bookId = b.id
            WHERE f.userId = :userId
              AND (:keyword IS NULL OR :keyword = ''
                   OR LOWER(b.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(b.author) LIKE LOWER(CONCAT('%', :keyword, '%')))
            ORDER BY f.createdAt DESC
            """,
            countQuery = """
            SELECT COUNT(b) FROM Book b
            JOIN Favorite f ON f.bookId = b.id
            WHERE f.userId = :userId
              AND (:keyword IS NULL OR :keyword = ''
                   OR LOWER(b.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(b.author) LIKE LOWER(CONCAT('%', :keyword, '%')))
            """)
    Page<Book> findFavorites(@Param("userId") Long userId, @Param("keyword") String keyword, Pageable pageable);
}