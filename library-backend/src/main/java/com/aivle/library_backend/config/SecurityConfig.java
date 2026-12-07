package com.aivle.library_backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

@Configuration
public class SecurityConfig {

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
                .logout(logout -> logout
                        .logoutUrl("/auth/logout")
                        .logoutSuccessHandler((request, response, authentication) -> response.setStatus(204))
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll())

                // H2 콘솔 허용
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))

                // 비로그인 예외 403 -> 401
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))

                // 규칙표
                .authorizeHttpRequests(auth -> auth
                        // h2-console
                        .requestMatchers("/h2-console/**").permitAll()

                        // 에러 메세지
                        .requestMatchers("/error").permitAll()

                        // everyone : 회원가입, 로그인 접근 가능
                        .requestMatchers("/auth/signup", "/auth/login").permitAll()

                        // everyone : 도서 목록 상세 후기 조회
                        .requestMatchers(HttpMethod.GET, "/books", "/books/**").permitAll()

                        // everyone : 후기 등록
                        .requestMatchers(HttpMethod.POST, "/books/*/reviews").permitAll()

                        // Review : 작성자 또는 admin 수정·삭제
                        .requestMatchers(HttpMethod.POST, "/books").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/books/*").hasRole("ADMIN")

                        // Review : admin 전체 후기 조회
                        .requestMatchers(HttpMethod.GET, "/books/*").hasRole("ADMIN")


                        // admin : 리뷰 수정 삭제
                        .requestMatchers(HttpMethod.PATCH, "/reviews/*").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/reviews/*").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/admin/reviews").hasRole("ADMIN")

                        // admin : 관리자 페이지
                        // API 엔드포인트 22번 /admin/reviews 때문에 필요 만약 지운다면 필요 없음
                        .requestMatchers("/admin/**").hasRole("ADMIN")

                        // user : 나머지 모두 가능
                        .anyRequest().authenticated()
                );
        return http.build();
    }
}
