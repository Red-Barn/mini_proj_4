package com.aivle.library_backend.controller;

import com.aivle.library_backend.domain.Favorite;
import com.aivle.library_backend.service.FavoriteService;


import jakarta.servlet.http.HttpSession;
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
    public List<Favorite> getMyFavorites(HttpSession session) {
        return favoriteService.getMyFavorites(getLoginUserId(session));
    }

    @PostMapping("/books/{id}/favorites")
    @ResponseStatus(HttpStatus.CREATED)
    public Favorite addFavorite(@PathVariable("id") Long bookId, HttpSession session) {
        return favoriteService.addFavorite(getLoginUserId(session), bookId);
    }

    @DeleteMapping("/books/{id}/favorites")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeFavorite(@PathVariable("id") Long bookId, HttpSession session) {
        favoriteService.removeFavorite(getLoginUserId(session), bookId);
    }

    // 통합 시 인증 담당자가 정한 세션 키 또는 인증 객체에 맞춰 이 메서드만 변경
    private Long getLoginUserId(HttpSession session) {
        Object userId = session.getAttribute("userId");
        if (!(userId instanceof Long id) || id <= 0)
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다");
        if (!"USER".equals(String.valueOf(session.getAttribute("role"))))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "사용자 권한이 필요합니다");
        return id;
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> conflict() {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("message", "즐겨찾기 저장에 실패했습니다 중복 등록 여부를 확인해 주세요"));
    }
}
