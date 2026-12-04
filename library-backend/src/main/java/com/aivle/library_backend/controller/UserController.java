package com.aivle.library_backend.controller;

import com.aivle.library_backend.dto.user.LoginRequest;
import com.aivle.library_backend.dto.user.SignupRequest;
import com.aivle.library_backend.dto.user.UserResponse;
import com.aivle.library_backend.dto.user.UserUpdateRequest;
import com.aivle.library_backend.security.LoginUser;
import com.aivle.library_backend.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;
    private final SecurityContextRepository securityContextRepository = new HttpSessionSecurityContextRepository();

    // 테스트용 CRUD : URL ID를 입력해서 변경 가능
    @GetMapping("/users/{id}")
    public UserResponse getUser(@PathVariable Long id){
        return userService.getById(id);
    }

    @PostMapping("/auth/signup")
    public UserResponse signupUser(@RequestBody @Valid SignupRequest request){
        return userService.signup(request);
    }

    @PatchMapping("/users/{id}")
    public UserResponse updateUser(@PathVariable Long id, @RequestBody @Valid UserUpdateRequest request){
        return userService.update(id, request);
    }

    @DeleteMapping("/users/{id}")
    public void deleteUser(@PathVariable Long id){
        userService.delete(id);
    }

    // 실제 CRUD : 로그인 어노테이션 @AuthenticationPrincipal을 사용해 정보 수정

    @GetMapping("/users/me")
    public UserResponse getMe(@AuthenticationPrincipal LoginUser loginUser){
        return userService.getById(loginUser.id());
    }

    @PatchMapping("/users/me")
    public UserResponse updateMe(@AuthenticationPrincipal LoginUser loginUser,
                                 @RequestBody @Valid UserUpdateRequest request){
        return userService.update(loginUser.id(), request);
    }

    @DeleteMapping("/users/me")
    public ResponseEntity<Void> deleteMe(@AuthenticationPrincipal LoginUser loginUser,
                                         HttpServletRequest httpRequest){
        userService.delete(loginUser.id());

        // 탈퇴 -> 로그인 정보 삭제 -> 세션 삭제
        SecurityContextHolder.clearContext();
        HttpSession session = httpRequest.getSession(false);
        if(session != null){
            session.invalidate();
        }

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/auth/login")
    public UserResponse login(@RequestBody @Valid LoginRequest request,
                              HttpServletRequest httpRequest,
                              HttpServletResponse httpResponse){
        // 비밀번호 확인
        UserResponse user = userService.login(request);

        // 1. Authentication 생성
        LoginUser loginUser = new LoginUser(user.getId(), user.getEmail(), user.getRole());
        Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(
                loginUser,          // 사용자
                null,               // 비밀번호(보관 안함)
                List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()))        // 권한
                );

        // 2. SecurityContext에 Authentication 저장
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);

        // 3. Session ID 교체 후 SecurityContext를 Session에 보관 -> JSESSIONID가 쿠키에 실림
        httpRequest.getSession(true);
        httpRequest.changeSessionId();
        securityContextRepository.saveContext(context, httpRequest, httpResponse);

        return user;
    }
}
