package com.aivle.library_backend.controller;

import com.aivle.library_backend.dto.book.BookCreateRequest;
import com.aivle.library_backend.dto.book.BookResponse;
import com.aivle.library_backend.dto.book.BookUpdateRequest;
import com.aivle.library_backend.exception.CustomException;
import com.aivle.library_backend.exception.ErrorCode;
import com.aivle.library_backend.security.LoginUser;
import com.aivle.library_backend.service.BookService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/books")
@RequiredArgsConstructor
public class BookController {

    private final BookService bookService;

    // 7. 도서 등록 (POST /books)
    @PostMapping
    public ResponseEntity<BookResponse> createBook(@Valid @RequestBody BookCreateRequest request) {
        BookResponse savedBook = bookService.createBook(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedBook);
    }

    // 5. 도서 목록 조회·검색·정렬 / 10. 도서 중복 검사 (GET /books)
    @GetMapping
    public ResponseEntity<?> getBooksOrCheckDuplicate(
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String content,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false, defaultValue = "latest") String sort,
            @RequestParam(defaultValue = "false") boolean favoriteOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "8") int size,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        if (title != null && content != null) {
            boolean duplicate = bookService.isDuplicate(title, content);
            return ResponseEntity.ok(Map.of("duplicate", duplicate));
        }

        if(favoriteOnly && loginUser == null){
            throw new CustomException(ErrorCode.UNAUTHORIZED, "로그인 후 즐겨찾기를 볼 수 있습니다.");
        }

        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 50);

        Long userId = (loginUser != null) ? loginUser.id() : null;
        return ResponseEntity.ok(bookService.getBooks(keyword, sort, userId, favoriteOnly, safePage, safeSize));
    }

    // 6. 도서 상세 조회 (GET /books/{id})
    @GetMapping("/{id}")
    public ResponseEntity<BookResponse> getBookById(
            @PathVariable Long id,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        Long userId = (loginUser != null) ? loginUser.id() : null;
        return ResponseEntity.ok(bookService.getBookById(id, userId));
    }

    // 8, 12. 도서 수정 및 표지 적용 (PATCH /books/{id})
    @PatchMapping("/{id}")
    public ResponseEntity<BookResponse> updateBook(
            @PathVariable Long id,
            @Valid @RequestBody BookUpdateRequest request
    ) {
        return ResponseEntity.ok(bookService.updateBook(id, request));
    }

    // 9. 도서 삭제 (DELETE /books/{id})
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBook(@PathVariable Long id) {
        bookService.deleteBook(id);
        return ResponseEntity.noContent().build();
    }
}