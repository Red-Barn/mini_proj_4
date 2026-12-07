package com.aivle.library_backend.controller;

import com.aivle.library_backend.dto.rental.RentalResponse;
import com.aivle.library_backend.security.LoginUser;
import com.aivle.library_backend.service.RentalService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

// 로그인 사용자는 세션(JSESSIONID)에서 가져옴, 비로그인 요청은 SecurityConfig에서 401
@RestController
@RequiredArgsConstructor
public class RentalController {
    private final RentalService service;

    @GetMapping("/users/me/rentals")
    public List<RentalResponse> list(@AuthenticationPrincipal LoginUser loginUser) {
        return service.list(loginUser);
    }

    @PostMapping("/books/{id}/rentals")
    @ResponseStatus(HttpStatus.CREATED)
    public RentalResponse rent(@PathVariable("id") long bookId,
            @AuthenticationPrincipal LoginUser loginUser) {
        return service.rent(loginUser, bookId);
    }

    @PatchMapping("/rentals/{id}/return")
    public RentalResponse returnBook(@PathVariable("id") long rentalId,
            @AuthenticationPrincipal LoginUser loginUser) {
        return service.returnBook(loginUser, rentalId);
    }
}
