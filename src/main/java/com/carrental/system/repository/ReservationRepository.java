package com.carrental.system.repository;

import com.carrental.system.model.Reservation;
import com.carrental.system.model.Vehicle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    // This query checks for overlapping dates for a specific vehicle
    // It ignores REJECTED, EXPIRED and CANCELLED reservations because those cars are free
    @Query("SELECT r FROM Reservation r WHERE r.vehicle = :vehicle " +
            "AND r.status NOT IN ('REJECTED', 'EXPIRED', 'CANCELLED') " +
            "AND (r.startDate <= :endDate AND r.endDate >= :startDate)")
    List<Reservation> findOverlappingReservations(
            @Param("vehicle") Vehicle vehicle,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    // Fetch all reservations for a specific customer
    List<Reservation> findByCustomerId(Long customerId);
}