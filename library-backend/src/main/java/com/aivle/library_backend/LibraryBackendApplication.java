package com.aivle.library_backend;

import com.aivle.library_backend.domain.Role;
import com.aivle.library_backend.domain.User;
import com.aivle.library_backend.dto.user.UserResponse;
import com.aivle.library_backend.repository.UserRepository;
import org.h2.command.Command;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@EnableJpaAuditing
@SpringBootApplication
public class LibraryBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(LibraryBackendApplication.class, args);
	}

	@Bean
	CommandLineRunner initAdmin(UserRepository userRepository){
		return args -> {
			userRepository.save(User.builder()
					.email("admin@example.com")
					.password("1234")
					.name("관리자")
					.role(Role.ADMIN)
					.build()
			);
		};
	}

}
