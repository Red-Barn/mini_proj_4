package com.aivle.library_backend;

import com.aivle.library_backend.domain.Book;
import com.aivle.library_backend.domain.Role;
import com.aivle.library_backend.domain.User;
import com.aivle.library_backend.repository.BookRepository;
import com.aivle.library_backend.repository.UserRepository;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

@EnableJpaAuditing
@SpringBootApplication
public class LibraryBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(LibraryBackendApplication.class, args);
	}

	@Bean
	CommandLineRunner initAdmin(UserRepository userRepository,
								PasswordEncoder passwordEncoder) {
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
							.build(),
					User.builder()
							.email("behoney1111@gmail.com")
							.password(passwordEncoder.encode("1234"))
							.name("김병헌")
							.role(Role.USER)
							.build()
			));
		};
	}

	@Bean
	CommandLineRunner initBooks(BookRepository bookRepository, ObjectMapper objectMapper) {
		return args -> {
			if (bookRepository.count() == 0) {
				ClassPathResource resource = new ClassPathResource("db.json");
				try (InputStream is = resource.getInputStream()) {
					JsonNode root = objectMapper.readTree(is);
					// json-server 형태({"books": [...]})와 최상위 배열([...]) 모두 대응
					JsonNode booksNode = root.has("books") ? root.get("books") : root;

					List<Book> books = new ArrayList<>();
					for (JsonNode node : booksNode) {
						books.add(Book.builder()
								.title(node.path("title").asText(""))
								.author(node.path("author").asText(""))
								.content(node.path("content").asText(""))
								.coverImageUrl(node.path("coverImageUrl").asText(""))
								.build());
					}
					bookRepository.saveAll(books);
				}
			}
		};
	}
}