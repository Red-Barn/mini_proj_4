package com.aivle.library_backend.favorites;

import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.List;
import java.util.Map;

@RestController
@Profile("favorites")
public class FavoriteController {
    private final FavoriteService service;
    private final FavoriteCurrentUser currentUser;

    public FavoriteController(FavoriteService service, FavoriteCurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping("/users/me/favorites")
    public List<FavoriteResponse> list(Principal principal) {
        return service.list(currentUser.requireUserId(principal));
    }

    @PostMapping("/books/{id}/favorites")
    @ResponseStatus(HttpStatus.CREATED)
    public FavoriteResponse add(@PathVariable("id") long bookId, Principal principal) {
        return service.add(currentUser.requireUserId(principal), bookId);
    }

    @DeleteMapping("/books/{id}/favorites")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable("id") long bookId, Principal principal) {
        service.remove(currentUser.requireUserId(principal), bookId);
    }

    // 동시 추가 요청도 DB 유니크 제약으로 차단, 다른 컨트롤러에는 적용하지 않음
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> conflict() {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("message", "즐겨찾기를 저장할 수 없습니다 중복 등록 여부를 확인해 주세요"));
    }
}
