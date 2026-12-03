package com.carrental.system.controller;

import com.carrental.system.dto.ReservationRequestDto;
import com.carrental.system.model.Reservation;
import com.carrental.system.service.ReservationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reservations")
@CrossOrigin(origins = "http://localhost:5173")
public class ReservationController {

    @Autowired
    private ReservationService reservationService;

    // Customer creates a request
    @PostMapping
    public ResponseEntity<String> createReservation(@RequestBody ReservationRequestDto dto) {
        String response = reservationService.createReservation(dto);
        if (response.startsWith("Error")) return ResponseEntity.badRequest().body(response);
        return ResponseEntity.ok(response);
    }

    // Employee approves or rejects
    @PutMapping("/{id}/status")
    public ResponseEntity<String> updateStatus(@PathVariable Long id, @RequestParam String status) {
        String response = reservationService.updateReservationStatus(id, status);
        if (response.startsWith("Error")) return ResponseEntity.badRequest().body(response);
        return ResponseEntity.ok(response);
    }

    // Customer pays
    @PostMapping("/{id}/pay")
    public ResponseEntity<String> pay(@PathVariable Long id) {
        String response = reservationService.payForReservation(id);
        if (response.startsWith("Error")) return ResponseEntity.badRequest().body(response);
        return ResponseEntity.ok(response);
    }

    // View history
    @GetMapping("/customer/{customerId}")
    public ResponseEntity<List<Reservation>> getCustomerReservations(@PathVariable Long customerId) {
        return ResponseEntity.ok(reservationService.getCustomerReservations(customerId));
    }

    // Employee confirms cancellation
    @PutMapping("/{id}/cancel")
    public ResponseEntity<String> cancelReservation(@PathVariable Long id) {
        String response = reservationService.processCancellation(id);
        if (response.startsWith("Error")) return ResponseEntity.badRequest().body(response);
        return ResponseEntity.ok(response);
    }
    // Get all reservations (For Employee)
    @GetMapping("/all")
    public ResponseEntity<List<Reservation>> getAllReservations() {
        return ResponseEntity.ok(reservationService.getAllReservations());
    }
}