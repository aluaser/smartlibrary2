package com.example.smartlibrary.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.smartlibrary.dto.CreateReservationRequest;
import com.example.smartlibrary.exception.BusinessException;
import com.example.smartlibrary.model.Book;
import com.example.smartlibrary.model.Reservation;
import com.example.smartlibrary.model.ReservationStatus;
import com.example.smartlibrary.model.User;
import com.example.smartlibrary.repository.ReservationRepository;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private BookService bookService;

    @InjectMocks
    private ReservationService reservationService;

    @Test
    void reserveBookShouldCreatePendingRecord() {
        CreateReservationRequest request = new CreateReservationRequest();
        request.setBookId("book1");
        User user = new User();
        user.setName("Aruzhan");
        user.setEmail("aruzhan@example.com");

        Book book = new Book("T", "A", "I", 3, 2);
        when(bookService.getBookById("book1")).thenReturn(book);
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Reservation result = reservationService.reserveBook(request, user);

        assertEquals(ReservationStatus.PENDING, result.getStatus());
        assertNotNull(result.getReservedAt());
        verify(reservationRepository).save(any(Reservation.class));
    }

    @Test
    void approveReservationShouldSetApprovedStatusAndDecreaseCopies() {
        Reservation reservation = new Reservation();
        reservation.setId("r1");
        reservation.setBookId("book1");
        reservation.setStatus(ReservationStatus.PENDING);
        when(reservationRepository.findById("r1")).thenReturn(Optional.of(reservation));
        when(reservationRepository.save(reservation)).thenReturn(reservation);

        Reservation result = reservationService.approveReservation("r1");

        assertEquals(ReservationStatus.APPROVED, result.getStatus());
        assertNotNull(result.getApprovedAt());
        verify(bookService).decrementAvailableCopies("book1");
    }

    @Test
    void rejectReservationShouldFailWhenNotPending() {
        Reservation reservation = new Reservation();
        reservation.setId("r2");
        reservation.setStatus(ReservationStatus.APPROVED);
        when(reservationRepository.findById("r2")).thenReturn(Optional.of(reservation));

        assertThrows(BusinessException.class, () -> reservationService.rejectReservation("r2"));
    }

    @Test
    void cancelApprovedReservationShouldReturnCopy() {
        User user = new User();
        user.setEmail("aruzhan@example.com");

        Reservation reservation = new Reservation();
        reservation.setId("r3");
        reservation.setBookId("book3");
        reservation.setMemberEmail("aruzhan@example.com");
        reservation.setStatus(ReservationStatus.APPROVED);
        when(reservationRepository.findById("r3")).thenReturn(Optional.of(reservation));
        when(reservationRepository.save(reservation)).thenReturn(reservation);

        Reservation result = reservationService.cancelReservation("r3", user);

        assertEquals(ReservationStatus.CANCELED, result.getStatus());
        verify(bookService).incrementAvailableCopies("book3");
    }

    @Test
    void listReservationsShouldUseCombinedFilterWhenBothParametersProvided() {
        when(reservationRepository.findByMemberEmailAndStatus("a@b.com", ReservationStatus.PENDING))
                .thenReturn(List.of(new Reservation()));

        List<Reservation> result = reservationService.listReservations("a@b.com", ReservationStatus.PENDING);

        assertEquals(1, result.size());
        verify(reservationRepository).findByMemberEmailAndStatus("a@b.com", ReservationStatus.PENDING);
    }
}
