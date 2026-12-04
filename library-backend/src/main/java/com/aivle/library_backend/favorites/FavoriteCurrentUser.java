package com.aivle.library_backend.favorites;

import java.security.Principal;

/**
 * 인증 담당자가 구현: 미로그인 401, USER 권한이 아니면 403
 * 검증한 로그인 사용자 ID만 반환하며 요청 파라미터의 userId를 신뢰하지 않음
 */
public interface FavoriteCurrentUser {
    long requireUserId(Principal principal);
}
