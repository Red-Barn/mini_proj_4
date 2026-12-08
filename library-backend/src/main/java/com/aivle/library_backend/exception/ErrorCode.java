package com.aivle.library_backend.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * 서비스 전체에서 사용하는 에러 코드 목록.
 * 응답 본문은 { status, code, message } 형태로 내려가며,
 * 프론트는 message 문구가 아니라 code 값으로 분기한다.
 */
@Getter
public enum ErrorCode {

    // ===== 공통 =====
    INVALID_INPUT(HttpStatus.BAD_REQUEST, "입력값이 올바르지 않습니다."),
    INVALID_JSON(HttpStatus.BAD_REQUEST, "요청 본문 형식이 올바르지 않습니다."),
    INVALID_PARAMETER(HttpStatus.BAD_REQUEST, "요청 값의 형식이 올바르지 않습니다."),
    INVALID_ID(HttpStatus.BAD_REQUEST, "올바른 ID가 필요합니다."),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "이 작업을 할 권한이 없습니다."),
    USER_ROLE_REQUIRED(HttpStatus.FORBIDDEN, "일반 사용자 계정으로만 이용할 수 있습니다."),
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "요청한 주소를 찾을 수 없습니다."),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "지원하지 않는 요청 방식입니다."),
    DATA_CONFLICT(HttpStatus.CONFLICT, "다른 데이터와 충돌하여 처리할 수 없습니다. 입력값을 확인해 주세요."),
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버에 문제가 발생했습니다. 잠시 후 다시 시도해 주세요."),

    // ===== 회원 / 인증 =====
    LOGIN_FAILED(HttpStatus.UNAUTHORIZED, "아이디(이메일) 또는 비밀번호가 올바르지 않습니다."),
    EMAIL_DUPLICATED(HttpStatus.CONFLICT, "이미 가입된 이메일입니다."),
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "사용자를 찾을 수 없습니다."),
    PASSWORD_MISMATCH(HttpStatus.BAD_REQUEST, "현재 비밀번호가 올바르지 않습니다."),
    PASSWORD_SAME_AS_OLD(HttpStatus.BAD_REQUEST, "새 비밀번호는 현재 비밀번호와 다르게 입력해 주세요."),
    USER_HAS_ACTIVE_RENTALS(HttpStatus.CONFLICT, "대여 중인 도서가 있어 탈퇴할 수 없습니다. 반납 후 다시 시도해 주세요."),

    // ===== 도서 =====
    BOOK_NOT_FOUND(HttpStatus.NOT_FOUND, "삭제되었거나 존재하지 않는 도서입니다."),
    BOOK_RENTED_CANNOT_DELETE(HttpStatus.CONFLICT, "대여 중인 도서는 삭제할 수 없습니다."),

    // ===== 대여 =====
    RENTAL_NOT_FOUND(HttpStatus.NOT_FOUND, "대여 기록을 찾을 수 없습니다."),
    BOOK_ALREADY_RENTED(HttpStatus.CONFLICT, "이미 대여 중인 도서입니다."),
    RENTAL_LIMIT_EXCEEDED(HttpStatus.CONFLICT, "대여는 최대 3권까지 가능합니다. 반납 후 다시 시도해 주세요."),
    RENTAL_NOT_OWNER(HttpStatus.FORBIDDEN, "본인이 대여한 도서만 반납할 수 있습니다."),
    RENTAL_ALREADY_RETURNED(HttpStatus.CONFLICT, "이미 반납한 도서입니다."),
    INVALID_RENTAL_STATUS(HttpStatus.BAD_REQUEST, "대여 상태는 RENTED, OVERDUE, RETURNED, ALL 중 하나여야 합니다."),

    // ===== 좋아요 =====
    LIKE_ALREADY_EXISTS(HttpStatus.CONFLICT, "이미 좋아요를 누른 도서입니다."),
    LIKE_NOT_FOUND(HttpStatus.NOT_FOUND, "좋아요 내역을 찾을 수 없습니다."),

    // ===== 즐겨찾기 =====
    FAVORITE_ALREADY_EXISTS(HttpStatus.CONFLICT, "이미 즐겨찾기에 추가한 도서입니다."),

    // ===== 후기 =====
    REVIEW_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 후기입니다."),
    REVIEW_CONTENT_REQUIRED(HttpStatus.BAD_REQUEST, "후기 내용을 입력해 주세요."),
    REVIEW_CONTENT_TOO_LONG(HttpStatus.BAD_REQUEST, "후기는 2000자 이하로 입력해 주세요."),
    REVIEW_FORBIDDEN(HttpStatus.FORBIDDEN, "후기 작성자 또는 관리자만 수정·삭제할 수 있습니다.");

    private final HttpStatus status;
    private final String message;

    ErrorCode(HttpStatus status, String message) {
        this.status = status;
        this.message = message;
    }
}
