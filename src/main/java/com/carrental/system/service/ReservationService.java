package com.carrental.system.service;

import com.carrental.system.dto.ReservationRequestDto;
import com.carrental.system.model.*;
import com.carrental.system.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
    @Autowired
    private ActivityLogService activityLogService;

    // 1. Customer creates a reservation (FR 7, 8, 19)
    public String createReservation(ReservationRequestDto dto) {
        Customer customer = customerRepository.findById(dto.getCustomerId()).orElseThrow();
        Vehicle vehicle = vehicleRepository.findById(dto.getVehicleId()).orElseThrow();

        // FR 23: the license must be valid for the whole rental period
        if (customer.getLicenseExpiryDate() != null && customer.getLicenseExpiryDate().isBefore(dto.getEndDate())) {
            return "Error: Your driving license expires before the end of the rental period.";
        }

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
        return updateReservationStatus(reservationId, status, null);
    }

    // Same as above but remembers WHICH employee made the decision (FR 33)
    @Transactional
    public String updateReservationStatus(Long reservationId, String status, Long employeeId) {
        Reservation reservation = reservationRepository.findById(reservationId).orElseThrow();

        if (!reservation.getStatus().equals("PENDING")) {
            return "Error: Only pending reservations can be approved or rejected.";
        }

        reservation.setStatus(status);
        if (status.equals("APPROVED")) {
            reservation.setApprovedAt(LocalDateTime.now()); // starts the 24h payment window
        }
        reservationRepository.save(reservation);

        activityLogService.log(employeeId, "Reservation " + status,
                "Reservation ID " + reservationId + " set to " + status);

        return "Success: Reservation status updated to " + status;
    }

    // 3. Customer pays from wallet (FR 27)
    @Transactional
    public String payForReservation(Long reservationId) {
        Reservation reservation = reservationRepository.findById(reservationId).orElseThrow();

        if (!reservation.getStatus().equals("APPROVED")) {
            return "Error: You can only pay for APPROVED reservations.";
        }

        // FR 26/27: payment must be done within 24 hours of approval
        if (reservation.getApprovedAt() != null
                && reservation.getApprovedAt().plusHours(24).isBefore(LocalDateTime.now())) {
            reservation.setStatus("EXPIRED");
            reservationRepository.save(reservation);
            return "Error: The 24-hour payment window has ended. The reservation expired.";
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
        return processCancellation(reservationId, null);
    }

    // Same as above but remembers WHICH employee confirmed it (FR 33)
    @Transactional
    public String processCancellation(Long reservationId, Long employeeId) {
        Reservation reservation = reservationRepository.findById(reservationId).orElseThrow();

        // The customer must have requested the cancellation first
        if (!reservation.getStatus().equals("CANCEL_REQUESTED")) {
            return "Error: Only reservations with a cancellation request can be cancelled.";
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

        activityLogService.log(employeeId, "Cancellation approved", "Cancellation confirmed for reservation ID " + reservationId);
        return "Success: Cancelled. Fine: $" + fine + ", Refunded: $" + refundAmount;
    }

    // 6. Customer asks to cancel a CONFIRMED reservation (an employee must approve it)
    @Transactional
    public String requestCancellation(Long reservationId, Long customerId) {
        Reservation reservation = reservationRepository.findById(reservationId).orElseThrow();

        if (!reservation.getCustomer().getId().equals(customerId)) {
            return "Error: This is not your reservation.";
        }
        if (!reservation.getStatus().equals("CONFIRMED")) {
            return "Error: Only confirmed reservations can be cancelled.";
        }

        reservation.setStatus("CANCEL_REQUESTED");
        reservationRepository.save(reservation);
        return "Success: Cancellation requested. An employee will review it.";
    }

    // 7. Employee declines the cancellation request -> reservation goes back to CONFIRMED
    @Transactional
    public String declineCancellation(Long reservationId) {
        return declineCancellation(reservationId, null);
    }

    @Transactional
    public String declineCancellation(Long reservationId, Long employeeId) {
        Reservation reservation = reservationRepository.findById(reservationId).orElseThrow();

        if (!reservation.getStatus().equals("CANCEL_REQUESTED")) {
            return "Error: This reservation has no cancellation request.";
        }

        reservation.setStatus("CONFIRMED");
        reservationRepository.save(reservation);
        activityLogService.log(employeeId, "Cancellation declined", "Cancellation declined for reservation ID " + reservationId);
        return "Success: Cancellation request declined.";
    }

    // FR 27: every minute, expire APPROVED reservations that were not paid within 24 hours
    @Scheduled(fixedRate = 60000)
    @Transactional
    public void expireUnpaidReservations() {
        LocalDateTime limit = LocalDateTime.now().minusHours(24);
        for (Reservation r : reservationRepository.findAll()) {
            if ("APPROVED".equals(r.getStatus()) && r.getApprovedAt() != null && r.getApprovedAt().isBefore(limit)) {
                r.setStatus("EXPIRED");
                reservationRepository.save(r);
            }
        }
    }

    // FR 30: numbers the employee sees before confirming a cancellation
    public Map<String, Object> getCancellationPreview(Reservation reservation) {
        LocalDate today = LocalDate.now();
        long totalDays = ChronoUnit.DAYS.between(reservation.getStartDate(), reservation.getEndDate());
        if (totalDays == 0) totalDays = 1;

        long daysUsed;
        if (today.isBefore(reservation.getStartDate())) {
            daysUsed = 0;
        } else if (today.isAfter(reservation.getEndDate())) {
            daysUsed = totalDays;
        } else {
            daysUsed = ChronoUnit.DAYS.between(reservation.getStartDate(), today);
        }
        long unusedDays = totalDays - daysUsed;
        if (unusedDays < 0) unusedDays = 0;

        double unusedCost = unusedDays * (reservation.getTotalCost() / totalDays);
        double fine = unusedCost * 0.20;

        Map<String, Object> preview = new HashMap<>();
        preview.put("daysUsed", daysUsed);
        preview.put("unusedDays", unusedDays);
        preview.put("fine", fine);
        preview.put("refund", unusedCost - fine);
        return preview;
    }

    public List<Reservation> getAllReservations() {
        return reservationRepository.findAll();
    }
}