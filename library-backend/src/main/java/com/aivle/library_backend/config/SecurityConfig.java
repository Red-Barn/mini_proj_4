
package com.aivle.library_backend.config;

import com.aivle.library_backend.exception.CustomException;
import com.aivle.library_backend.exception.ErrorCode;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.web.servlet.HandlerExceptionResolver;

@Configuration
public class SecurityConfig {

    // Security 필터에서 난 401/403도 GlobalExceptionHandler를 거쳐 { status, code, message } 형식으로 응답
    private final HandlerExceptionResolver exceptionResolver;

    public SecurityConfig(@Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver) {
        this.exceptionResolver = exceptionResolver;
    }

    @Bean
    public PasswordEncoder passwordEncoder(){
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception{
        http
                // 필요 없는 기본 기능 끄기
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())

                // 로그아웃 POST /auth/logout -> 세션 삭제 후 204
                .logout(logout -> logout
                        .logoutUrl("/auth/logout")
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT))
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll())

                // H2 콘솔 허용
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))

                // 비로그인 401(UNAUTHORIZED), 권한 부족 403(FORBIDDEN)을 JSON 에러 형식으로 응답
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, authException) ->
                                exceptionResolver.resolveException(request, response, null,
                                        new CustomException(ErrorCode.UNAUTHORIZED)))
                        .accessDeniedHandler((request, response, accessDeniedException) ->
                                exceptionResolver.resolveException(request, response, null,
                                        new CustomException(ErrorCode.FORBIDDEN))))

                // 규칙표
                .authorizeHttpRequests(auth -> auth
                        // 누구나 (비로그인 포함)
                        .requestMatchers("/h2-console/**", "/error").permitAll()
                        .requestMatchers("/auth/signup", "/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/books", "/books/**").permitAll()

                        // ADMIN 전용: 도서 등록·수정·삭제, 관리자 페이지
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/books").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/books/*").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/books/*").hasRole("ADMIN")

                        // USER 전용: 좋아요, 즐겨찾기, 후기 작성
                        .requestMatchers("/books/*/likes").hasRole("USER")
                        .requestMatchers("/books/*/favorites", "/users/me/favorites").hasRole("USER")
                        .requestMatchers(HttpMethod.POST, "/books/*/reviews").hasRole("USER")

                        // USER(본인 것) + ADMIN(전부): 후기 수정, 삭제
                        .requestMatchers(HttpMethod.PATCH, "/reviews/*").hasAnyRole("USER", "ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/reviews/*").hasAnyRole("USER", "ADMIN")

                        // 나머지: 로그인만 하면 됨 (내 정보, 탈퇴, 대여 등)
                        .anyRequest().authenticated()
                );
        return http.build();
    }
}
