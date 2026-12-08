package com.aivle.library_backend.exception;

/**
 * 모든 에러 응답의 공통 형식: { "status": 404, "code": "BOOK_NOT_FOUND", "message": "..." }
 */
public record ErrorResponse(int status, String code, String message) {

    public static ErrorResponse of(ErrorCode errorCode) {
        return of(errorCode, errorCode.getMessage());
    }

    public static ErrorResponse of(ErrorCode errorCode, String message) {
        return new ErrorResponse(errorCode.getStatus().value(), errorCode.name(), message);
    }
}
