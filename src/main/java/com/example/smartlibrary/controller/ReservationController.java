package com.example.smartlibrary.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.smartlibrary.dto.CreateReservationRequest;
import com.example.smartlibrary.model.Reservation;
import com.example.smartlibrary.model.ReservationStatus;
import com.example.smartlibrary.model.User;
import com.example.smartlibrary.model.UserRole;
import com.example.smartlibrary.service.AuthService;
import com.example.smartlibrary.service.ReservationService;

@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    private final ReservationService reservationService;
    private final AuthService authService;

    public ReservationController(ReservationService reservationService, AuthService authService) {
        this.reservationService = reservationService;
        this.authService = authService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Reservation reserveBook(
            @RequestHeader(value = "X-Auth-Token", required = false) String token,
            @RequestBody CreateReservationRequest request) {
        User user = authService.requireAnyRole(token, UserRole.READER, UserRole.LIBRARIAN, UserRole.ADMIN, UserRole.SUPER_ADMIN);
        return reservationService.reserveBook(request, user);
    }

    @PostMapping("/{id}/approve")
    public Reservation approveReservation(
            @RequestHeader(value = "X-Auth-Token", required = false) String token,
            @PathVariable String id) {
        authService.requireAnyRole(token, UserRole.LIBRARIAN, UserRole.ADMIN, UserRole.SUPER_ADMIN);
        return reservationService.approveReservation(id);
    }

    @PostMapping("/{id}/reject")
    public Reservation rejectReservation(
            @RequestHeader(value = "X-Auth-Token", required = false) String token,
            @PathVariable String id) {
        authService.requireAnyRole(token, UserRole.LIBRARIAN, UserRole.ADMIN, UserRole.SUPER_ADMIN);
        return reservationService.rejectReservation(id);
    }

    @PostMapping("/{id}/cancel")
    public Reservation cancelReservation(
            @RequestHeader(value = "X-Auth-Token", required = false) String token,
            @PathVariable String id) {
        User user = authService.requireAnyRole(token, UserRole.READER, UserRole.LIBRARIAN, UserRole.ADMIN, UserRole.SUPER_ADMIN);
        return reservationService.cancelReservation(id, user);
    }

    @GetMapping
    public List<Reservation> listReservations(
            @RequestHeader(value = "X-Auth-Token", required = false) String token,
            @RequestParam(required = false) String memberEmail,
            @RequestParam(required = false) ReservationStatus status) {
        authService.requireAnyRole(token, UserRole.LIBRARIAN, UserRole.ADMIN, UserRole.SUPER_ADMIN);
        return reservationService.listReservations(memberEmail, status);
    }

    @GetMapping("/my")
    public List<Reservation> listMyReservations(
            @RequestHeader(value = "X-Auth-Token", required = false) String token) {
        User user = authService.requireAnyRole(token, UserRole.READER, UserRole.LIBRARIAN, UserRole.ADMIN, UserRole.SUPER_ADMIN);
        return reservationService.listMyReservations(user);
    }
}
