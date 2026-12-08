package com.aivle.library_backend.controller;

import com.aivle.library_backend.dto.admin.AdminRentalResponse;
import com.aivle.library_backend.dto.admin.AdminSummaryResponse;
import com.aivle.library_backend.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    // 관리자 대시보드 요약 통계
    @GetMapping("/summary")
    public ResponseEntity<AdminSummaryResponse> getSummary() {
        return ResponseEntity.ok(adminService.getSummary());
    }

    // 관리자 대여 목록 조회 (status: RENTED | OVERDUE | RETURNED | ALL)
    @GetMapping("/rentals")
    public ResponseEntity<List<AdminRentalResponse>> getRentals(
            @RequestParam(required = false, defaultValue = "RENTED") String status
    ) {
        return ResponseEntity.ok(adminService.getRentals(status));
    }
}