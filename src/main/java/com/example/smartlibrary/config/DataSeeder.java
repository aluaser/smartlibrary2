package com.example.smartlibrary.config;

import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.example.smartlibrary.model.Book;
import com.example.smartlibrary.repository.BookRepository;

@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seedBooks(BookRepository bookRepository) {
        return args -> {
            List<Book> initialBooks = List.of(
                    new Book(
                            "Atomic Habits",
                            "James Clear",
                            "9780735211292",
                            "https://covers.openlibrary.org/b/isbn/9780735211292-L.jpg",
                            5,
                            5),
                    new Book(
                            "The Subtle Art of Not Giving a F*ck",
                            "Mark Manson",
                            "9780062457714",
                            "https://covers.openlibrary.org/b/isbn/9780062457714-L.jpg",
                            4,
                            4),
                    new Book(
                            "1984",
                            "George Orwell",
                            "9780451524935",
                            "https://covers.openlibrary.org/b/isbn/9780451524935-L.jpg",
                            6,
                            6),
                    new Book(
                            "The Alchemist",
                            "Paulo Coelho",
                            "9780061122415",
                            "https://covers.openlibrary.org/b/isbn/9780061122415-L.jpg",
                            4,
                            4),
                    new Book(
                            "Harry Potter and the Sorcerer's Stone",
                            "J.K. Rowling",
                            "9780590353427",
                            "https://covers.openlibrary.org/b/isbn/9780590353427-L.jpg",
                            7,
                            7),
                    new Book(
                            "Sapiens: A Brief History of Humankind",
                            "Yuval Noah Harari",
                            "9780062316097",
                            "https://covers.openlibrary.org/b/isbn/9780062316097-L.jpg",
                            5,
                            5));

            for (Book book : initialBooks) {
                if (bookRepository.findByIsbn(book.getIsbn()).isEmpty()) {
                    bookRepository.save(book);
                }
            }
        };
    }
}
