package com.aivle.library_backend.controller;

import com.aivle.library_backend.service.RentalService.RentalResponse;
import com.aivle.library_backend.service.RentalService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class RentalController {
    private final RentalService service;

    @GetMapping("/users/me/rentals")
    public List<RentalResponse> list(@RequestParam(value = "userId", required = false) Long userId) {
        return service.list(userId);
    }

    @PostMapping("/books/{id}/rentals")
    @ResponseStatus(HttpStatus.CREATED)
    public RentalResponse rent(@PathVariable("id") long bookId,
            @RequestParam(value = "userId", required = false) Long userId) {
        return service.rent(userId, bookId);
    }

    @PatchMapping("/rentals/{id}/return")
    public RentalResponse returnBook(@PathVariable("id") long rentalId,
            @RequestParam(value = "userId", required = false) Long userId) {
        return service.returnBook(userId, rentalId);
    }
}
