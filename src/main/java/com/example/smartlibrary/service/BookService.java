package com.example.smartlibrary.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.example.smartlibrary.dto.CreateBookRequest;
import com.example.smartlibrary.exception.BusinessException;
import com.example.smartlibrary.exception.NotFoundException;
import com.example.smartlibrary.model.Book;
import com.example.smartlibrary.model.ReservationStatus;
import com.example.smartlibrary.repository.BookRepository;
import com.example.smartlibrary.repository.ReservationRepository;

@Service
public class BookService {

    private static final Logger log = LoggerFactory.getLogger(BookService.class);
    private final BookRepository bookRepository;
    private final ReservationRepository reservationRepository;

    public BookService(BookRepository bookRepository, ReservationRepository reservationRepository) {
        this.bookRepository = bookRepository;
        this.reservationRepository = reservationRepository;
    }

    public List<Book> searchBooks(String query, boolean availableOnly) {
        log.info("Кітап іздеу: query='{}', availableOnly={}", query, availableOnly);
        List<Book> books;
        if (query == null || query.isBlank()) {
            books = availableOnly
                    ? bookRepository.findByAvailableCopiesGreaterThan(0)
                    : bookRepository.findAll();
        } else {
            books = bookRepository.findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCaseOrIsbnContainingIgnoreCase(
                    query,
                    query,
                    query);
            if (availableOnly) {
                books = books.stream().filter(book -> book.getAvailableCopies() > 0).toList();
            }
        }
        log.info("Табылған кітап саны: {}", books.size());
        return books;
    }

    public Book getBookById(String id) {
        return bookRepository.findById(id).orElseThrow(() -> new NotFoundException("Кітап табылмады: " + id));
    }

    public Book createBook(CreateBookRequest request) {
        validateBookRequest(request);
        log.info("Кітап қосу: title='{}', author='{}'", request.getTitle(), request.getAuthor());
        Book book = new Book(
                request.getTitle().trim(),
                request.getAuthor().trim(),
                request.getIsbn().trim(),
                request.getCoverUrl() == null ? "" : request.getCoverUrl().trim(),
                request.getTotalCopies(),
                request.getTotalCopies());
        Book saved = bookRepository.save(book);
        log.info("Кітап қосылды: id={}", saved.getId());
        return saved;
    }

    public Book updateBook(String bookId, CreateBookRequest request) {
        validateBookRequest(request);
        Book existing = getBookById(bookId);
        int checkedOutCopies = existing.getTotalCopies() - existing.getAvailableCopies();
        if (request.getTotalCopies() < checkedOutCopies) {
            throw new BusinessException("Жалпы дана саны берілген даналардан аз болмауы керек");
        }

        existing.setTitle(request.getTitle().trim());
        existing.setAuthor(request.getAuthor().trim());
        existing.setIsbn(request.getIsbn().trim());
        existing.setCoverUrl(request.getCoverUrl() == null ? "" : request.getCoverUrl().trim());
        existing.setTotalCopies(request.getTotalCopies());
        existing.setAvailableCopies(request.getTotalCopies() - checkedOutCopies);

        Book saved = bookRepository.save(existing);
        log.info("Кітап жаңартылды: id={}, title='{}'", saved.getId(), saved.getTitle());
        return saved;
    }

    public Book decrementAvailableCopies(String bookId) {
        Book book = getBookById(bookId);
        if (book.getAvailableCopies() <= 0) {
            throw new BusinessException("Кітаптың бос данасы жоқ: " + book.getTitle());
        }
        book.setAvailableCopies(book.getAvailableCopies() - 1);
        Book saved = bookRepository.save(book);
        log.info("Қолжетімді дана азайтылды: bookId={}, availableCopies={}", saved.getId(), saved.getAvailableCopies());
        return saved;
    }

    public Book incrementAvailableCopies(String bookId) {
        Book book = getBookById(bookId);
        if (book.getAvailableCopies() >= book.getTotalCopies()) {
            throw new BusinessException("Бұл кітаптың барлық данасы қайтарылған: " + book.getTitle());
        }
        book.setAvailableCopies(book.getAvailableCopies() + 1);
        Book saved = bookRepository.save(book);
        log.info("Қолжетімді дана артты: bookId={}, availableCopies={}", saved.getId(), saved.getAvailableCopies());
        return saved;
    }

    public void deleteBook(String bookId) {
        Book book = getBookById(bookId);
        boolean hasActiveReservations = reservationRepository.existsByBookIdAndStatusIn(
                bookId,
                List.of(ReservationStatus.PENDING, ReservationStatus.APPROVED));
        if (hasActiveReservations) {
            throw new BusinessException("Осы кітап бойынша белсенді броньдар бар, алдымен оларды жабыңыз");
        }
        bookRepository.deleteById(bookId);
        log.info("Кітап өшірілді: id={}, title='{}'", bookId, book.getTitle());
    }

    private void validateBookRequest(CreateBookRequest request) {
        if (request == null) {
            throw new BusinessException("Кітап деректері міндетті");
        }
        if (request.getTitle() == null || request.getTitle().isBlank()) {
            throw new BusinessException("Атауы міндетті");
        }
        if (request.getAuthor() == null || request.getAuthor().isBlank()) {
            throw new BusinessException("Авторы міндетті");
        }
        if (request.getIsbn() == null || request.getIsbn().isBlank()) {
            throw new BusinessException("ISBN міндетті");
        }
        if (request.getTotalCopies() <= 0) {
            throw new BusinessException("Дана саны 0-ден үлкен болуы керек");
        }
    }
}
