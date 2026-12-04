package com.aivle.library_backend.repository;

import com.aivle.library_backend.domain.Book;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookRepository extends JpaRepository<Book, Long> {
}