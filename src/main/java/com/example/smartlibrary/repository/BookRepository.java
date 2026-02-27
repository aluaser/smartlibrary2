package com.example.smartlibrary.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.example.smartlibrary.model.Book;

public interface BookRepository extends MongoRepository<Book, String> {

    List<Book> findByAvailableCopiesGreaterThan(int threshold);
    Optional<Book> findByIsbn(String isbn);

    List<Book> findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCaseOrIsbnContainingIgnoreCase(
            String title,
            String author,
            String isbn);
}
