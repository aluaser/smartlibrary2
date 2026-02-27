package com.example.smartlibrary.service;

import java.time.Instant;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.example.smartlibrary.dto.CreateReservationRequest;
import com.example.smartlibrary.exception.BusinessException;
import com.example.smartlibrary.exception.NotFoundException;
import com.example.smartlibrary.model.Book;
import com.example.smartlibrary.model.Reservation;
import com.example.smartlibrary.model.ReservationStatus;
import com.example.smartlibrary.model.User;
import com.example.smartlibrary.repository.ReservationRepository;

@Service
public class ReservationService {

    private static final Logger log = LoggerFactory.getLogger(ReservationService.class);
    private final ReservationRepository reservationRepository;
    private final BookService bookService;

    public ReservationService(ReservationRepository reservationRepository, BookService bookService) {
        this.reservationRepository = reservationRepository;
        this.bookService = bookService;
    }

    public Reservation reserveBook(CreateReservationRequest request, User user) {
        validateReservationRequest(request);
        Book book = bookService.getBookById(request.getBookId());
        if (book.getAvailableCopies() <= 0) {
            throw new BusinessException("Кітаптың бос данасы жоқ: " + book.getTitle());
        }

        log.info("Бронь өтінімін жасау: userId={}, userEmail={}, bookId={}", user.getId(), user.getEmail(), request.getBookId());
        Reservation reservation = new Reservation(
                request.getBookId(),
                user.getName(),
                user.getEmail(),
                ReservationStatus.PENDING,
                Instant.now());

        Reservation saved = reservationRepository.save(reservation);
        log.info("Бронь өтінімі жасалды: reservationId={}", saved.getId());
        return saved;
    }

    public Reservation approveReservation(String reservationId) {
        Reservation reservation = getById(reservationId);
        if (reservation.getStatus() != ReservationStatus.PENDING) {
            throw new BusinessException("Тек PENDING броньды растауға болады");
        }

        bookService.decrementAvailableCopies(reservation.getBookId());
        reservation.setStatus(ReservationStatus.APPROVED);
        reservation.setApprovedAt(Instant.now());
        Reservation saved = reservationRepository.save(reservation);
        log.info("Бронь расталды: reservationId={}", saved.getId());
        return saved;
    }

    public Reservation rejectReservation(String reservationId) {
        Reservation reservation = getById(reservationId);
        if (reservation.getStatus() != ReservationStatus.PENDING) {
            throw new BusinessException("Тек PENDING броньды қабылдамауға болады");
        }

        reservation.setStatus(ReservationStatus.REJECTED);
        reservation.setRejectedAt(Instant.now());
        Reservation saved = reservationRepository.save(reservation);
        log.info("Бронь қабылданбады: reservationId={}", saved.getId());
        return saved;
    }

    public Reservation cancelReservation(String reservationId, User user) {
        Reservation reservation = getById(reservationId);
        if (!reservation.getMemberEmail().equalsIgnoreCase(user.getEmail())) {
            throw new BusinessException("Сіз тек өз броніңізді ғана болдырмай аласыз");
        }
        if (reservation.getStatus() == ReservationStatus.CANCELED || reservation.getStatus() == ReservationStatus.REJECTED) {
            throw new BusinessException("Бұл броньды болдырмау мүмкін емес");
        }

        if (reservation.getStatus() == ReservationStatus.APPROVED) {
            bookService.incrementAvailableCopies(reservation.getBookId());
        } else if (reservation.getStatus() != ReservationStatus.PENDING) {
            throw new BusinessException("Бұл броньды болдырмау мүмкін емес");
        }

        reservation.setStatus(ReservationStatus.CANCELED);
        reservation.setCanceledAt(Instant.now());
        Reservation saved = reservationRepository.save(reservation);
        log.info("Бронь пайдаланушы тарапынан болдырылмады: reservationId={}, userEmail={}", saved.getId(), user.getEmail());
        return saved;
    }

    public List<Reservation> listMyReservations(User user) {
        return reservationRepository.findByMemberEmail(user.getEmail());
    }

    public List<Reservation> listReservations(String memberEmail, ReservationStatus status) {
        log.info("Бронь тізімі: memberEmail={}, status={}", memberEmail, status);
        if (memberEmail != null && !memberEmail.isBlank() && status != null) {
            return reservationRepository.findByMemberEmailAndStatus(memberEmail, status);
        }
        if (memberEmail != null && !memberEmail.isBlank()) {
            return reservationRepository.findByMemberEmail(memberEmail);
        }
        if (status != null) {
            return reservationRepository.findByStatus(status);
        }
        return reservationRepository.findAll();
    }

    private Reservation getById(String reservationId) {
        return reservationRepository.findById(reservationId)
                .orElseThrow(() -> new NotFoundException("Бронь табылмады: " + reservationId));
    }

    private void validateReservationRequest(CreateReservationRequest request) {
        if (request == null) {
            throw new BusinessException("Бронь сұранысы міндетті");
        }
        if (request.getBookId() == null || request.getBookId().isBlank()) {
            throw new BusinessException("bookId міндетті");
        }
    }
}
