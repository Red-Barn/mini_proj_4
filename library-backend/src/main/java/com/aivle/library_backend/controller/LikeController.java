package com.aivle.library_backend.controller;

import com.aivle.library_backend.security.LoginUser;
import com.aivle.library_backend.service.LikeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/books/{bookId}/likes")
@RequiredArgsConstructor
public class LikeController {

    private final LikeService likeService;

    // 13. 좋아요 등록 (POST /books/{bookId}/likes)
    @PostMapping
    public ResponseEntity<Void> addLike(
            @PathVariable Long bookId,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        likeService.addLike(bookId, loginUser.id());
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    // 14. 좋아요 취소 (DELETE /books/{bookId}/likes)
    @DeleteMapping
    public ResponseEntity<Void> removeLike(
            @PathVariable Long bookId,
            @AuthenticationPrincipal LoginUser loginUser
    ) {
        likeService.removeLike(bookId, loginUser.id());
        return ResponseEntity.noContent().build();
    }
}