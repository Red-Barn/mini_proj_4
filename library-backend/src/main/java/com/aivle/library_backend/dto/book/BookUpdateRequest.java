package com.aivle.library_backend.dto.book;

import jakarta.validation.constraints.Size;

public record BookUpdateRequest(
        @Size(max = 100, message = "제목은 100자 이내여야 합니다.")
        String title,

        @Size(max = 50, message = "저자는 50자 이내여야 합니다.")
        String author,

        String content,

        String coverImageUrl
) {
}