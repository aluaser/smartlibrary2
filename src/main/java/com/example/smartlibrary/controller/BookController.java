package com.example.smartlibrary.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.smartlibrary.dto.CreateBookRequest;
import com.example.smartlibrary.model.Book;
import com.example.smartlibrary.model.UserRole;
import com.example.smartlibrary.service.AuthService;
import com.example.smartlibrary.service.BookService;

@RestController
@RequestMapping("/api/books")
public class BookController {

    private final BookService bookService;
    private final AuthService authService;

    public BookController(BookService bookService, AuthService authService) {
        this.bookService = bookService;
        this.authService = authService;
    }

    @GetMapping
    public List<Book> searchBooks(
            @RequestParam(required = false) String query,
            @RequestParam(defaultValue = "false") boolean availableOnly) {
        return bookService.searchBooks(query, availableOnly);
    }

    @GetMapping("/{id}")
    public Book getBookById(@PathVariable String id) {
        return bookService.getBookById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Book createBook(
            @RequestHeader(value = "X-Auth-Token", required = false) String token,
            @RequestBody CreateBookRequest request) {
        authService.requireAnyRole(token, UserRole.LIBRARIAN, UserRole.ADMIN, UserRole.SUPER_ADMIN);
        return bookService.createBook(request);
    }

    @PatchMapping("/{id}")
    public Book updateBook(
            @RequestHeader(value = "X-Auth-Token", required = false) String token,
            @PathVariable String id,
            @RequestBody CreateBookRequest request) {
        authService.requireAnyRole(token, UserRole.LIBRARIAN, UserRole.ADMIN, UserRole.SUPER_ADMIN);
        return bookService.updateBook(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBook(
            @RequestHeader(value = "X-Auth-Token", required = false) String token,
            @PathVariable String id) {
        authService.requireAnyRole(token, UserRole.LIBRARIAN, UserRole.ADMIN, UserRole.SUPER_ADMIN);
        bookService.deleteBook(id);
    }
}
