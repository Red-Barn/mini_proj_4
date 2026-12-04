package com.aivle.library_backend.controller;

import com.aivle.library_backend.dto.book.BookCreateRequest;
import com.aivle.library_backend.dto.book.BookResponse;
import com.aivle.library_backend.dto.book.BookUpdateRequest;
import com.aivle.library_backend.service.BookService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/books")
@RequiredArgsConstructor
public class BookController {

    private final BookService bookService;

    // 1. 도서 등록 (POST /books)
    @PostMapping
    public ResponseEntity<BookResponse> createBook(@Valid @RequestBody BookCreateRequest request) {
        BookResponse savedBook = bookService.createBook(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedBook);
    }

    // 2. 도서 전체 목록 조회 (GET /books)
    @GetMapping
    public ResponseEntity<List<BookResponse>> getAllBooks() {
        return ResponseEntity.ok(bookService.getAllBooks());
    }

    // 3. 도서 상세 조회 (GET /books/{id})
    @GetMapping("/{id}")
    public ResponseEntity<BookResponse> getBookById(@PathVariable Long id) {
        return ResponseEntity.ok(bookService.getBookById(id));
    }

    // 4. 도서 수정 및 표지 적용 (PATCH /books/{id})
    @PatchMapping("/{id}")
    public ResponseEntity<BookResponse> updateBook(
            @PathVariable Long id,
            @Valid @RequestBody BookUpdateRequest request
    ) {
        return ResponseEntity.ok(bookService.updateBook(id, request));
    }

    // 5. 도서 삭제 (DELETE /books/{id})
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBook(@PathVariable Long id) {
        bookService.deleteBook(id);
        return ResponseEntity.noContent().build();
    }
}