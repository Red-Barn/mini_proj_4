package com.aivle.library_backend.favorites;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FavoriteServiceTest {
    private final FavoriteRepository repository = mock(FavoriteRepository.class);
    private final FavoriteBookLookup books = mock(FavoriteBookLookup.class);
    private final FavoriteService service = new FavoriteService(repository, books);

    @Test void missingBookCannotBeAdded() {
        when(books.exists(10)).thenReturn(false);
        assertEquals(404, assertThrows(ResponseStatusException.class,
                () -> service.add(1, 10)).getStatusCode().value());
        verify(repository, never()).saveAndFlush(any());
    }

    @Test void duplicateCannotBeAdded() {
        when(books.exists(10)).thenReturn(true);
        when(repository.existsByUserIdAndBookId(1L, 10L)).thenReturn(true);
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> service.add(1, 10)).getStatusCode().value());
        verify(repository, never()).saveAndFlush(any());
    }

    @Test void createsFavoriteForAuthenticatedUser() {
        when(books.exists(10)).thenReturn(true);
        when(repository.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
        FavoriteResponse result = service.add(1, 10);
        assertEquals(10L, result.bookId());
        verify(repository).saveAndFlush(argThat(f -> f.getUserId() == 1 && f.getBookId() == 10));
    }

    @Test void listsOnlyCurrentUsersFavoritesAndLoadsBooksInBatch() {
        when(repository.findAllByUserIdOrderByCreatedAtDescIdDesc(1L))
                .thenReturn(List.of(new Favorite(1, 10), new Favorite(1, 20)));
        when(books.findAllByIds(Set.of(10L, 20L)))
                .thenReturn(Map.of(10L, new FavoriteBookLookup.BookSummary(10L, "도서", "저자", "")));
        var result = service.list(1);
        assertEquals(1, result.size());
        assertEquals("도서", result.get(0).book().title());
        verify(repository).findAllByUserIdOrderByCreatedAtDescIdDesc(1L);
        verify(books).findAllByIds(Set.of(10L, 20L));
    }

    @Test void deleteIsAlwaysScopedToCurrentUser() {
        service.remove(2, 10);
        verify(repository).deleteByUserIdAndBookId(2L, 10L);
        verifyNoMoreInteractions(repository);
    }
}
