package com.example.smartlibrary.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.smartlibrary.exception.BusinessException;
import com.example.smartlibrary.dto.CreateBookRequest;
import com.example.smartlibrary.model.Book;
import com.example.smartlibrary.model.ReservationStatus;
import com.example.smartlibrary.repository.BookRepository;
import com.example.smartlibrary.repository.ReservationRepository;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    @Mock
    private BookRepository bookRepository;

    @Mock
    private ReservationRepository reservationRepository;

    @InjectMocks
    private BookService bookService;

    @Test
    void decrementAvailableCopiesShouldFailWhenNoCopies() {
        Book book = new Book("T", "A", "I", 1, 0);
        book.setId("b1");
        when(bookRepository.findById("b1")).thenReturn(Optional.of(book));

        assertThrows(BusinessException.class, () -> bookService.decrementAvailableCopies("b1"));
    }

    @Test
    void incrementAvailableCopiesShouldIncreaseAndSave() {
        Book book = new Book("T", "A", "I", 2, 1);
        book.setId("b1");
        when(bookRepository.findById("b1")).thenReturn(Optional.of(book));
        when(bookRepository.save(book)).thenReturn(book);

        Book updated = bookService.incrementAvailableCopies("b1");

        assertEquals(2, updated.getAvailableCopies());
        verify(bookRepository).save(book);
    }

    @Test
    void searchBooksShouldUseAvailableQueryWhenNoSearchText() {
        when(bookRepository.findByAvailableCopiesGreaterThan(anyInt()))
                .thenReturn(List.of(new Book("T1", "A1", "I1", 1, 1)));

        List<Book> result = bookService.searchBooks("", true);

        assertEquals(1, result.size());
        verify(bookRepository).findByAvailableCopiesGreaterThan(0);
    }

    @Test
    void createBookShouldFailWhenRequestIsInvalid() {
        assertThrows(BusinessException.class, () -> bookService.createBook(null));
    }

    @Test
    void updateBookShouldRecalculateAvailableCopies() {
        Book existing = new Book("Old", "Author", "ISBN", 5, 2);
        existing.setId("b1");
        when(bookRepository.findById("b1")).thenReturn(Optional.of(existing));
        when(bookRepository.save(existing)).thenReturn(existing);

        CreateBookRequest request = new CreateBookRequest();
        request.setTitle("New");
        request.setAuthor("New Author");
        request.setIsbn("NEW-ISBN");
        request.setCoverUrl("");
        request.setTotalCopies(6);

        Book updated = bookService.updateBook("b1", request);

        assertEquals(3, updated.getAvailableCopies());
        assertEquals(6, updated.getTotalCopies());
        assertEquals("New", updated.getTitle());
        verify(bookRepository).save(existing);
    }

    @Test
    void deleteBookShouldFailWhenHasActiveReservations() {
        Book book = new Book("T", "A", "I", 1, 1);
        book.setId("b1");
        when(bookRepository.findById("b1")).thenReturn(Optional.of(book));
        when(reservationRepository.existsByBookIdAndStatusIn("b1", List.of(ReservationStatus.PENDING, ReservationStatus.APPROVED)))
                .thenReturn(true);

        assertThrows(BusinessException.class, () -> bookService.deleteBook("b1"));
    }
}
