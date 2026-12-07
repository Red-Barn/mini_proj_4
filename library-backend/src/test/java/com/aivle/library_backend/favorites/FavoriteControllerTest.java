package com.aivle.library_backend.favorites;
import com.aivle.library_backend.controller.FavoriteController;
import com.aivle.library_backend.service.FavoriteService;
import com.aivle.library_backend.security.LoginUser;
import com.aivle.library_backend.domain.Role;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FavoriteControllerTest {
    private final FavoriteService service = mock(FavoriteService.class);
    private final FavoriteController controller = new FavoriteController(service);
    @Test void anonymousReturns401WithoutCallingService() {
        assertEquals(401, assertThrows(ResponseStatusException.class,
                () -> controller.getMyFavorites(null)).getStatusCode().value());
        verifyNoInteractions(service);
    }
    @Test void adminReturns403WithoutCallingService() {
        assertEquals(403, assertThrows(ResponseStatusException.class,
                () -> controller.addFavorite(10L, new LoginUser(1L,"admin@example.invalid",Role.ADMIN))).getStatusCode().value());
        verifyNoInteractions(service);
    }
    @Test void usesAuthenticatedUserForAllOperations() {
        LoginUser user = new LoginUser(2L,"user@example.invalid",Role.USER);
        controller.getMyFavorites(user);
        controller.addFavorite(10L,user);
        controller.removeFavorite(10L,user);
        verify(service).getMyFavorites(2L);
        verify(service).addFavorite(2L,10L);
        verify(service).removeFavorite(2L,10L);
    }
}
