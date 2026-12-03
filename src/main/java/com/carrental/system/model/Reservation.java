package com.carrental.system.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "reservations")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Reservation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long reservationId;

    private LocalDate startDate;
    private LocalDate endDate;
    private Double totalCost;
    private String status; // PENDING, APPROVED, CONFIRMED, etc.
    private Double fine;
    private Double refundAmount;
    private String branchLocation;
    private LocalDateTime approvedAt; // used for the 24h payment window (FR 26, 27)

    // Associations: A reservation belongs to ONE customer and ONE vehicle
    @ManyToOne
    @JoinColumn(name = "customer_id")
    private Customer customer;

    @ManyToOne
    @JoinColumn(name = "vehicle_id")
    private Vehicle vehicle;
}