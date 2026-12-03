package com.carrental.system.service;

import com.carrental.system.dto.ReservationRequestDto;
import com.carrental.system.model.*;
import com.carrental.system.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class ReservationService {

    @Autowired
    private ActivityLogRepository activityLogRepository;
    @Autowired
    private ReservationRepository reservationRepository;
    @Autowired
    private CustomerRepository customerRepository;
    @Autowired
    private VehicleRepository vehicleRepository;
    @Autowired
    private WalletTransactionRepository transactionRepository;
    @Autowired
    private WalletRepository walletRepository;

    // 1. Customer creates a reservation (FR 7, 8, 19)
    public String createReservation(ReservationRequestDto dto) {
        Customer customer = customerRepository.findById(dto.getCustomerId()).orElseThrow();
        Vehicle vehicle = vehicleRepository.findById(dto.getVehicleId()).orElseThrow();

        // Check for overlapping dates
        List<Reservation> overlaps = reservationRepository.findOverlappingReservations(
                vehicle, dto.getStartDate(), dto.getEndDate());

        if (!overlaps.isEmpty()) {
            return "Error: Vehicle is already booked for these dates.";
        }

        // Calculate Cost (FR 36)
        long days = ChronoUnit.DAYS.between(dto.getStartDate(), dto.getEndDate());
        if (days <= 0) days = 1; // Minimum 1 day charge
        double totalCost = days * vehicle.getDailyRate();

        // Create Reservation
        Reservation reservation = new Reservation();
        reservation.setCustomer(customer);
        reservation.setVehicle(vehicle);
        reservation.setStartDate(dto.getStartDate());
        reservation.setEndDate(dto.getEndDate());
        reservation.setTotalCost(totalCost);
        reservation.setStatus("PENDING"); // Waiting for employee approval
        reservation.setBranchLocation("Main Branch - Cairo"); // Hardcoded single branch

        reservationRepository.save(reservation);
        return "Success: Reservation requested! Cost is $" + totalCost;
    }

    // 2. Employee approves/rejects (FR 10)
    @Transactional
    public String updateReservationStatus(Long reservationId, String status) {
        Reservation reservation = reservationRepository.findById(reservationId).orElseThrow();

        if (!reservation.getStatus().equals("PENDING")) {
            return "Error: Only pending reservations can be approved or rejected.";
        }

        reservation.setStatus(status);
        reservationRepository.save(reservation);

        // LOG THE ACTION (FR 34)
        ActivityLog log = new ActivityLog();
        log.setAction("Reservation " + status);
        log.setTimestamp(LocalDateTime.now());
        log.setDetails("Employee updated reservation ID " + reservationId + " to " + status);
        // Since we don't have the logged-in employee ID yet, we leave employee as null for now.
        activityLogRepository.save(log);

        return "Success: Reservation status updated to " + status;
    }

    // 3. Customer pays from wallet (FR 27)
    @Transactional
    public String payForReservation(Long reservationId) {
        Reservation reservation = reservationRepository.findById(reservationId).orElseThrow();

        if (!reservation.getStatus().equals("APPROVED")) {
            return "Error: You can only pay for APPROVED reservations.";
        }

        Customer customer = reservation.getCustomer();
        Wallet wallet = customer.getWallet();

        if (wallet.getBalance() < reservation.getTotalCost()) {
            return "Error: Insufficient wallet balance. Please top up.";
        }

        // Deduct balance
        wallet.setBalance(wallet.getBalance() - reservation.getTotalCost());
        walletRepository.save(wallet);

        // Record Transaction
        WalletTransaction tx = new WalletTransaction();
        tx.setType("PAYMENT");
        tx.setAmount(reservation.getTotalCost());
        tx.setDate(LocalDateTime.now());
        tx.setReference("RES-" + reservationId);
        tx.setStatus("SUCCESS");
        tx.setWallet(wallet);
        transactionRepository.save(tx);

        // Confirm Reservation
        reservation.setStatus("CONFIRMED");
        reservationRepository.save(reservation);

        return "Success: Payment successful! Reservation confirmed.";
    }

    // 4. Get all reservations for a customer
    public List<Reservation> getCustomerReservations(Long customerId) {
        return reservationRepository.findByCustomerId(customerId);
    }

    // 5. Process Cancellation & Refund (FR 31)
    @Transactional
    public String processCancellation(Long reservationId) {
        Reservation reservation = reservationRepository.findById(reservationId).orElseThrow();

        // Only CONFIRMED reservations can be cancelled
        if (!reservation.getStatus().equals("CONFIRMED")) {
            return "Error: Only confirmed reservations can be cancelled.";
        }

        // 1. Calculate Days
        LocalDate today = LocalDate.now();
        long totalDays = ChronoUnit.DAYS.between(reservation.getStartDate(), reservation.getEndDate());
        if (totalDays == 0) totalDays = 1; // Prevent division by zero

        long daysUsed;
        if (today.isBefore(reservation.getStartDate())) {
            daysUsed = 0; // Cancelled before pickup
        } else if (today.isAfter(reservation.getEndDate())) {
            daysUsed = totalDays; // Rental is already over
        } else {
            daysUsed = ChronoUnit.DAYS.between(reservation.getStartDate(), today);
        }

        long unusedDays = totalDays - daysUsed;
        if (unusedDays < 0) unusedDays = 0;

        // 2. Calculate Cost, Fine, and Refund
        double costPerDay = reservation.getTotalCost() / totalDays;
        double unusedCost = unusedDays * costPerDay;
        double fine = unusedCost * 0.20; // 20% fine
        double refundAmount = unusedCost - fine;

        // 3. Update Reservation Status
        reservation.setStatus("CANCELLED");
        reservation.setFine(fine);
        reservation.setRefundAmount(refundAmount);
        reservationRepository.save(reservation);

        // 4. Refund to Wallet
        if (refundAmount > 0) {
            Customer customer = reservation.getCustomer();
            Wallet wallet = customer.getWallet();
            wallet.setBalance(wallet.getBalance() + refundAmount);
            walletRepository.save(wallet);

            // 5. Record Refund Transaction
            WalletTransaction tx = new WalletTransaction();
            tx.setType("REFUND");
            tx.setAmount(refundAmount);
            tx.setDate(LocalDateTime.now());
            tx.setReference("REF-" + reservationId);
            tx.setStatus("SUCCESS");
            tx.setWallet(wallet);
            transactionRepository.save(tx);
        }

        return "Success: Cancelled. Fine: $" + fine + ", Refunded: $" + refundAmount;
    }
}