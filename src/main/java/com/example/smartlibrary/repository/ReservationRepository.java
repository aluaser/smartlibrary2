package com.example.smartlibrary.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.example.smartlibrary.model.Reservation;
import com.example.smartlibrary.model.ReservationStatus;

public interface ReservationRepository extends MongoRepository<Reservation, String> {

    List<Reservation> findByStatus(ReservationStatus status);

    List<Reservation> findByMemberEmail(String memberEmail);

    List<Reservation> findByMemberEmailAndStatus(String memberEmail, ReservationStatus status);

    boolean existsByBookIdAndStatusIn(String bookId, Collection<ReservationStatus> statuses);
}
