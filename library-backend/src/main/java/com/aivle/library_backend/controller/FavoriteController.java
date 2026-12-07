package com.aivle.library_backend.controller;

import com.aivle.library_backend.domain.Favorite;
import com.aivle.library_backend.service.FavoriteService;


import com.aivle.library_backend.security.LoginUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Map;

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
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다");
        if (loginUser.role() != com.aivle.library_backend.domain.Role.USER)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "사용자 권한이 필요합니다");
        return loginUser.id();
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> conflict() {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("message", "즐겨찾기 저장에 실패했습니다 중복 등록 여부를 확인해 주세요"));
    }
}
