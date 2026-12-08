package com.aivle.library_backend.service;

import com.aivle.library_backend.domain.Book;
import com.aivle.library_backend.dto.book.BookCreateRequest;
import com.aivle.library_backend.dto.book.BookPageResponse;
import com.aivle.library_backend.dto.book.BookResponse;
import com.aivle.library_backend.dto.book.BookUpdateRequest;
import com.aivle.library_backend.exception.CustomException;
import com.aivle.library_backend.repository.BookRepository;
import com.aivle.library_backend.repository.FavoriteRepository;
import com.aivle.library_backend.repository.LikeRepository;
import com.aivle.library_backend.repository.RentalRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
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
    private final LikeRepository likeRepository;
    private final RentalRepository rentalRepository;
    private final FavoriteRepository favoriteRepository;

    // 7. 도서 등록
    @Transactional
    public BookResponse createBook(BookCreateRequest request) {
        Book book = Book.builder()
                .title(request.title())
                .author(request.author())
                .content(request.content())
                .coverImageUrl(request.coverImageUrl())
                .build();

        Book savedBook = bookRepository.save(book);
        return BookResponse.from(savedBook, 0L);
    }

    // 5. 도서 목록 조회·검색·정렬·즐겨찾기 (페이지 단위)
    public BookPageResponse getBooks(String keyword, String sort, Long userId,
                                     boolean favoriteOnly, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);

        Page<Book> books;
        if(favoriteOnly){
            books = bookRepository.findFavorites(userId, keyword, pageable);
        } else {
            String sortType = (sort == null) ? "latest" : sort.toLowerCase();
            books = switch (sortType) {
                case "updated" -> bookRepository.findAllOrderByUpdated(keyword, pageable);
                case "title" -> bookRepository.findAllOrderByTitle(keyword, pageable);
                case "likes" -> bookRepository.findAllOrderByLikes(keyword, pageable);
                default -> bookRepository.findAllOrderByLatest(keyword, pageable);
            };
        }

        Page<BookResponse> result = books.map(book -> {
            long likeCount = likeRepository.countByBookId(book.getId());
            boolean liked = userId != null && likeRepository.existsByUserIdAndBookId(userId, book.getId());
            return BookResponse.from(book, likeCount, liked);
        });

        return BookPageResponse.from(result);
    }
    // 10. 도서 중복 검사
    public boolean isDuplicate(String title, String content) {
        return bookRepository.existsByTitleAndContentAndDeletedAtIsNull(title, content);
    }

    // 6. 도서 상세 조회 (likeCount, liked, rentable 포함)
    public BookResponse getBookById(Long id, Long userId) {
        Book book = findBookOrThrow(id);
        long likeCount = likeRepository.countByBookId(id);
        boolean liked = userId != null && likeRepository.existsByUserIdAndBookId(userId, id);
        boolean rentable = !rentalRepository.existsByBookIdAndReturnedAtIsNull(id); // 대여 중이 아니면 대여 가능
        return BookResponse.from(book, likeCount, liked, rentable);
    }

    // 8, 12. 도서 수정 및 표지 적용
    @Transactional
    public BookResponse updateBook(Long id, BookUpdateRequest request) {
        Book book = findBookOrThrow(id);
        book.update(
                request.title(),
                request.author(),
                request.content(),
                request.coverImageUrl()
        );
        long likeCount = likeRepository.countByBookId(id);
        return BookResponse.from(book, likeCount);
    }

    // 9. 도서 삭제 (즐겨찾기만 지우고 좋아요 후기 대여 이력 유지)
    @Transactional
    public void deleteBook(Long id) {
        Book book = findBookOrThrow(id);
        // 반납 안 된 대여가 있으면 삭제 불가
        if (rentalRepository.existsByBookIdAndReturnedAtIsNull(id)) {
            throw new CustomException(HttpStatus.CONFLICT, "대여 중인 도서는 삭제할 수 없습니다.");
        }

        favoriteRepository.deleteByBookId(id);
        book.delete();
    }

    private Book findBookOrThrow(Long id) {
        return bookRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "도서를 찾을 수 없습니다. id=" + id
                ));
    }
}