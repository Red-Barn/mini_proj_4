package com.aivle.library_backend.favorites;

import com.aivle.library_backend.controller.FavoriteController;
import com.aivle.library_backend.service.FavoriteService;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FavoriteControllerTest {
    private final FavoriteService service = mock(FavoriteService.class);
    private final FavoriteController controller = new FavoriteController(service);

    @Test void anonymousReturns401WithoutCallingService() {
        assertEquals(401, assertThrows(ResponseStatusException.class,
                () -> controller.getMyFavorites(new MockHttpSession())).getStatusCode().value());
        verifyNoInteractions(service);
    }

    @Test void adminReturns403WithoutCallingService() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("userId", 1L);
        session.setAttribute("role", "ADMIN");
        assertEquals(403, assertThrows(ResponseStatusException.class,
                () -> controller.addFavorite(10L, session)).getStatusCode().value());
        verifyNoInteractions(service);
    }

    @Test void usesUserFromSession() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("userId", 2L);
        session.setAttribute("role", "USER");
        controller.removeFavorite(10L, session);
        verify(service).removeFavorite(2L, 10L);
    }
}
