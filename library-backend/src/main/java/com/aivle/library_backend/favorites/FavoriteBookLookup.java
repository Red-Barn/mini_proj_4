package com.aivle.library_backend.favorites;

import java.util.Map;
import java.util.Set;

/** 팀 BookRepository를 연결할 포트, 목록 도서는 한 번에 조회 */
public interface FavoriteBookLookup {
    boolean exists(long bookId);
    Map<Long, BookSummary> findAllByIds(Set<Long> bookIds);

    record BookSummary(Long id, String title, String author, String coverImageUrl) {}
}
