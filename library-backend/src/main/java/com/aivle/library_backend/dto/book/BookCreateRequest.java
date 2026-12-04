package com.aivle.library_backend.dto.book;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BookCreateRequest(
        @NotBlank(message = "제목은 필수입니다.")
        @Size(max = 100, message = "제목은 100자 이내여야 합니다.")
        String title,

        @NotBlank(message = "저자는 필수입니다.")
        @Size(max = 50, message = "저자는 50자 이내여야 합니다.")
        String author,

        @NotBlank(message = "내용은 필수입니다.")
        String content,

        String coverImageUrl
) {
}