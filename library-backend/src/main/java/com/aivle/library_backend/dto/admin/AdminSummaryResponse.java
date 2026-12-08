package com.aivle.library_backend.dto.admin;

public record AdminSummaryResponse(
        long totalBooks,
        long activeRentals,
        long overdueRentals,
        long activeUsers
) {
}