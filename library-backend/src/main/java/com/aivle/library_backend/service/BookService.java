package com.aivle.library_backend.service;

import com.aivle.library_backend.domain.Book;
import com.aivle.library_backend.repository.BookRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookService {

    private final BookRepository bookRepository;

    // 1. 도서 등록
    @Transactional
    public Book createBook(Book book) {
        return bookRepository.save(book);
    }

    // 2. 도서 전체 목록 조회
    public List<Book> getAllBooks() {
        return bookRepository.findAll();
    }

    // 3. 도서 상세 조회
    public Book getBookById(Long id) {
        return findBookOrThrow(id);
    }

    // 4. 도서 수정 및 표지 적용 (PATCH)
    @Transactional
    public Book updateBook(Long id, Book updatedBook) {
        Book book = findBookOrThrow(id);
        book.update(
                updatedBook.getTitle(),
                updatedBook.getAuthor(),
                updatedBook.getContent(),
                updatedBook.getCoverImageUrl()
        );
        return book;
    }

    // 5. 도서 삭제
    @Transactional
    public void deleteBook(Long id) {
        Book book = findBookOrThrow(id);
        bookRepository.delete(book);
    }

    // 공통 조회 및 예외 처리 헬퍼 메서드
    private Book findBookOrThrow(Long id) {
        return bookRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "도서를 찾을 수 없습니다. id=" + id
                ));
    }
}