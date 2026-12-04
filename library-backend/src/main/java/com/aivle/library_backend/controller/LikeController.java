package com.aivle.library_backend.controller;

import com.aivle.library_backend.service.LikeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/books/{bookId}/likes")
@RequiredArgsConstructor
public class LikeController {

    private final LikeService likeService;

    // 13. 좋아요 등록 (POST /books/{bookId}/likes?userId=1)
    @PostMapping
    public ResponseEntity<Void> addLike(
            @PathVariable Long bookId,
            @RequestParam Long userId
    ) {
        likeService.addLike(bookId, userId);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    // 14. 좋아요 취소 (DELETE /books/{bookId}/likes?userId=1)
    @DeleteMapping
    public ResponseEntity<Void> removeLike(
            @PathVariable Long bookId,
            @RequestParam Long userId
    ) {
        likeService.removeLike(bookId, userId);
        return ResponseEntity.noContent().build();
    }
}