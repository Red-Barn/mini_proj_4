package com.aivle.library_backend.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * 서비스에서 던지는 유일한 비즈니스 예외.
 * 상태 코드와 기본 메시지는 ErrorCode가 정하고, 필요할 때만 메시지를 덮어쓴다.
 */
@Getter
public class CustomException extends RuntimeException {
    private final ErrorCode errorCode;

    public CustomException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }

    public CustomException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public HttpStatus getStatus() {
        return errorCode.getStatus();
    }
}
