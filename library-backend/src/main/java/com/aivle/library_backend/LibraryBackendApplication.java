package com.aivle.library_backend;

import com.aivle.library_backend.domain.Book;
import com.aivle.library_backend.domain.Role;
import com.aivle.library_backend.domain.User;
import com.aivle.library_backend.repository.BookRepository;
import com.aivle.library_backend.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

@EnableJpaAuditing
@SpringBootApplication
public class LibraryBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(LibraryBackendApplication.class, args);
	}

	@Bean
	CommandLineRunner initAdmin(UserRepository userRepository,
								PasswordEncoder passwordEncoder){
		return args -> {
			userRepository.saveAll(List.of(
					User.builder()
							.email("admin@example.com")
							.password(passwordEncoder.encode("1234"))
							.name("관리자")
							.role(Role.ADMIN)
							.build(),
					User.builder()
							.email("red_barn@naver.com")
							.password(passwordEncoder.encode("1234"))
							.name("김연신")
							.role(Role.USER)
							.build()
			));
		};
	}

	@Bean
	CommandLineRunner initBooks(BookRepository bookRepository) {
		return args -> {
			if (bookRepository.count() == 0) {
				bookRepository.saveAll(List.of(
						Book.builder()
								.title("다람쥐 JPA")
								.author("김영한")
								.content("JPA 핵심 정리")
								.coverImageUrl("")
								.build(),
						Book.builder()
								.title("가나다 자바")
								.author("남궁성")
								.content("자바 기초 문법")
								.coverImageUrl("")
								.build(),
						Book.builder()
								.title("나비 스프링")
								.author("홍길동")
								.content("스프링 부트 실습")
								.coverImageUrl("")
								.build()
				));
			}
		};
	}
}