package com.aivle.library_backend.controller;

import com.aivle.library_backend.domain.Favorite;
import com.aivle.library_backend.domain.Role;
import com.aivle.library_backend.exception.CustomException;
import com.aivle.library_backend.exception.ErrorCode;
import com.aivle.library_backend.security.LoginUser;
import com.aivle.library_backend.service.FavoriteService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class FavoriteController {
    private final FavoriteService favoriteService;

    public FavoriteController(FavoriteService favoriteService) {
        this.favoriteService = favoriteService;
    }

    @GetMapping("/users/me/favorites")
    public List<Favorite> getMyFavorites(@AuthenticationPrincipal LoginUser loginUser) {
        return favoriteService.getMyFavorites(getLoginUserId(loginUser));
    }

    @PostMapping("/books/{id}/favorites")
    @ResponseStatus(HttpStatus.CREATED)
    public Favorite addFavorite(@PathVariable("id") Long bookId, @AuthenticationPrincipal LoginUser loginUser) {
        return favoriteService.addFavorite(getLoginUserId(loginUser), bookId);
    }

    @DeleteMapping("/books/{id}/favorites")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeFavorite(@PathVariable("id") Long bookId, @AuthenticationPrincipal LoginUser loginUser) {
        favoriteService.removeFavorite(getLoginUserId(loginUser), bookId);
    }

    private Long getLoginUserId(LoginUser loginUser) {
        if (loginUser == null || loginUser.id() == null || loginUser.id() <= 0)
            throw new CustomException(ErrorCode.UNAUTHORIZED);
        if (loginUser.role() != Role.USER)
            throw new CustomException(ErrorCode.USER_ROLE_REQUIRED);
        return loginUser.id();
    }
}
