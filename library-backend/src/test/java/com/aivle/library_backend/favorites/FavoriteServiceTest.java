package com.aivle.library_backend.favorites;

import com.aivle.library_backend.domain.Favorite;
import com.aivle.library_backend.repository.FavoriteRepository;
import com.aivle.library_backend.service.FavoriteService;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FavoriteServiceTest {
    private final FavoriteRepository repository = mock(FavoriteRepository.class);
    private final FavoriteService service = new FavoriteService(repository);

    @Test void missingBookReturns404() {
        assertEquals(404, assertThrows(ResponseStatusException.class,
                () -> service.addFavorite(1L, 10L)).getStatusCode().value());
        verify(repository, never()).saveAndFlush(any());
    }

    @Test void duplicateReturns409() {
        when(repository.countBookById(10L)).thenReturn(1L);
        when(repository.existsByUserIdAndBookId(1L, 10L)).thenReturn(true);
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> service.addFavorite(1L, 10L)).getStatusCode().value());
        verify(repository, never()).saveAndFlush(any());
    }

    @Test void addsForCurrentUser() {
        when(repository.countBookById(10L)).thenReturn(1L);
        when(repository.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
        Favorite result = service.addFavorite(1L, 10L);
        assertEquals(1L, result.getUserId());
        assertEquals(10L, result.getBookId());
        assertNotNull(result.getCreatedAt());
    }

    @Test void listsOnlyCurrentUser() {
        when(repository.findAllByUserIdOrderByCreatedAtDescIdDesc(1L))
                .thenReturn(List.of(new Favorite(1L, 10L)));
        assertEquals(10L, service.getMyFavorites(1L).get(0).getBookId());
        verify(repository).findAllByUserIdOrderByCreatedAtDescIdDesc(1L);
    }

    @Test void deletesOnlyCurrentUsersFavorite() {
        service.removeFavorite(2L, 10L);
        verify(repository).deleteByUserIdAndBookId(2L, 10L);
    }
}
