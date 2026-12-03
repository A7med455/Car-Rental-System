package com.carrental.system.controller;

import com.carrental.system.model.Customer;
import com.carrental.system.model.Person;
import com.carrental.system.model.Reservation;
import com.carrental.system.model.Vehicle;
import com.carrental.system.model.WalletTransaction;
import com.carrental.system.repository.CustomerRepository;
import com.carrental.system.repository.VehicleRepository;
import com.carrental.system.service.ActivityLogService;
import com.carrental.system.service.FileStorageService;
import com.carrental.system.service.ReservationService;
import com.carrental.system.service.VehicleService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Controller
@RequestMapping("/employee")
public class EmployeeController {

    @Autowired
    private ReservationService reservationService;
    @Autowired
    private VehicleService vehicleService;
    @Autowired
    private VehicleRepository vehicleRepository;
    @Autowired
    private CustomerRepository customerRepository;
    @Autowired
    private FileStorageService fileStorageService;
    @Autowired
    private ActivityLogService activityLogService;

    // id of the logged-in employee (saved in the session at login)
    private Long employeeId(HttpSession session) {
        return ((Person) session.getAttribute("user")).getId();
    }

    // ---------- Reservation requests (pending) ----------

    @GetMapping("/reservations")
    public String reservations(Model model) {
        List<Reservation> pending = new ArrayList<>();
        for (Reservation r : reservationService.getAllReservations()) {
            if ("PENDING".equals(r.getStatus())) pending.add(r);
        }
        model.addAttribute("pending", pending);
        model.addAttribute("today", LocalDate.now()); // used to check license / age eligibility
        return "employee-reservations";
    }

    @PostMapping("/reservations/{id}/status")
    public String updateStatus(@PathVariable Long id, @RequestParam String status,
                               HttpSession session, RedirectAttributes ra) {
        ra.addFlashAttribute("msg", reservationService.updateReservationStatus(id, status, employeeId(session)));
        return "redirect:/employee/reservations";
    }

    // ---------- All reservation records: active / pending / past (FR 14) ----------

    @GetMapping("/records")
    public String records(@RequestParam(defaultValue = "ALL") String filter, Model model) {
        LocalDate today = LocalDate.now();
        List<Reservation> result = new ArrayList<>();
        for (Reservation r : reservationService.getAllReservations()) {
            String s = r.getStatus();
            boolean closed = s.equals("REJECTED") || s.equals("CANCELLED") || s.equals("EXPIRED");
            boolean past = closed || r.getEndDate().isBefore(today);
            boolean active = !past && (s.equals("APPROVED") || s.equals("CONFIRMED") || s.equals("CANCEL_REQUESTED"));
            boolean pending = s.equals("PENDING");

            if (filter.equals("ALL")
                    || (filter.equals("PENDING") && pending)
                    || (filter.equals("ACTIVE") && active)
                    || (filter.equals("PAST") && past)) {
                result.add(r);
            }
        }
        result.sort((a, b) -> b.getReservationId().compareTo(a.getReservationId())); // newest first
        model.addAttribute("records", result);
        model.addAttribute("filter", filter);
        return "employee-records";
    }

    // ---------- Cancellation requests sent by customers (FR 30) ----------

    @GetMapping("/cancellations")
    public String cancellations(Model model) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Reservation r : reservationService.getAllReservations()) {
            if ("CANCEL_REQUESTED".equals(r.getStatus())) {
                Map<String, Object> row = new HashMap<>();
                row.put("r", r);
                row.put("p", reservationService.getCancellationPreview(r)); // days used, fine, refund
                rows.add(row);
            }
        }
        model.addAttribute("requests", rows);
        return "employee-cancellations";
    }

    // Approve: applies the fine and refunds the wallet
    @PostMapping("/cancellations/{id}")
    public String approveCancel(@PathVariable Long id, HttpSession session, RedirectAttributes ra) {
        ra.addFlashAttribute("msg", reservationService.processCancellation(id, employeeId(session)));
        return "redirect:/employee/cancellations";
    }

    @PostMapping("/cancellations/{id}/decline")
    public String declineCancel(@PathVariable Long id, HttpSession session, RedirectAttributes ra) {
        ra.addFlashAttribute("msg", reservationService.declineCancellation(id, employeeId(session)));
        return "redirect:/employee/cancellations";
    }

    // ---------- Customers: account details + rental history (FR 12) ----------

    @GetMapping("/customers")
    public String customers(Model model) {
        model.addAttribute("customers", customerRepository.findAll());
        return "employee-customers";
    }

    @GetMapping("/customers/{id}")
    public String customerDetails(@PathVariable Long id, Model model) {
        Customer customer = customerRepository.findById(id).orElse(null);
        if (customer == null) return "redirect:/employee/customers";
        model.addAttribute("customer", customer);
        model.addAttribute("reservations", reservationService.getCustomerReservations(id));
        return "employee-customer-details";
    }

    // Employee rates a customer from 1 to 5 (FR 10)
    @PostMapping("/customers/{id}/rating")
    public String rateCustomer(@PathVariable Long id, @RequestParam double rating,
                               HttpSession session, RedirectAttributes ra) {
        Customer customer = customerRepository.findById(id).orElse(null);
        if (customer == null || rating < 1 || rating > 5) {
            ra.addFlashAttribute("msg", "Error: Rating must be from 1 to 5.");
            return "redirect:/employee/customers";
        }
        customer.setRating(rating);
        customerRepository.save(customer);
        activityLogService.log(employeeId(session), "Customer rated", "Rated customer ID " + id + " with " + rating);
        ra.addFlashAttribute("msg", "Success: Rating saved.");
        return "redirect:/employee/customers/" + id;
    }

    // ---------- Payments of all customers (FR 34) ----------

    @GetMapping("/payments")
    public String payments(Model model) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Customer c : customerRepository.findAll()) {
            if (c.getWallet() == null || c.getWallet().getTransactions() == null) continue;
            for (WalletTransaction t : c.getWallet().getTransactions()) {
                Map<String, Object> row = new HashMap<>();
                row.put("customer", c.getFirstName() + " " + c.getLastName());
                row.put("type", t.getType());
                row.put("amount", t.getAmount());
                row.put("date", t.getDate());
                row.put("reference", t.getReference());
                row.put("status", t.getStatus());
                rows.add(row);
            }
        }
        rows.sort((a, b) -> ((LocalDateTime) b.get("date")).compareTo((LocalDateTime) a.get("date"))); // newest first
        model.addAttribute("payments", rows);
        return "employee-payments";
    }

    // ---------- Vehicles: list / add / edit / delete ----------

    @GetMapping("/vehicles")
    public String vehicles(Model model) {
        model.addAttribute("vehicles", vehicleService.getAllVehicles());
        return "employee-vehicles";
    }

    @PostMapping("/vehicles/add")
    public String addVehicle(@ModelAttribute Vehicle vehicle, @RequestParam("images") MultipartFile[] images,
                             HttpSession session, RedirectAttributes ra) {
        try {
            Vehicle saved = vehicleService.addVehicle(vehicle);
            saveImages(saved.getVehicleId(), images);
            activityLogService.log(employeeId(session), "Vehicle added", "Added vehicle " + saved.getPlateNumber());
            ra.addFlashAttribute("msg", "Success: Vehicle added.");
        } catch (Exception e) {
            ra.addFlashAttribute("msg", "Error: Could not add vehicle (plate number may already exist).");
        }
        return "redirect:/employee/vehicles";
    }

    @GetMapping("/vehicles/{id}/edit")
    public String editPage(@PathVariable Long id, Model model) {
        Vehicle vehicle = vehicleRepository.findById(id).orElse(null);
        if (vehicle == null) return "redirect:/employee/vehicles";
        model.addAttribute("vehicle", vehicle);
        return "employee-vehicle-edit";
    }

    @PostMapping("/vehicles/{id}/edit")
    public String edit(@PathVariable Long id, @ModelAttribute Vehicle vehicle,
                       @RequestParam("images") MultipartFile[] images, HttpSession session, RedirectAttributes ra) {
        try {
            vehicleService.updateVehicle(id, vehicle);
            saveImages(id, images);
            activityLogService.log(employeeId(session), "Vehicle updated", "Updated vehicle " + vehicle.getPlateNumber());
            ra.addFlashAttribute("msg", "Success: Vehicle updated.");
        } catch (Exception e) {
            ra.addFlashAttribute("msg", "Error: Could not update vehicle (plate number may already exist).");
        }
        return "redirect:/employee/vehicles";
    }

    // Remove one photo from the vehicle (database + file on disk)
    @PostMapping("/vehicles/{id}/images/delete")
    public String deleteImage(@PathVariable Long id, @RequestParam String url,
                              HttpSession session, RedirectAttributes ra) {
        if (vehicleService.removeImageFromVehicle(id, url)) {
            fileStorageService.deleteFile(url);
            activityLogService.log(employeeId(session), "Vehicle photo removed", "Removed a photo of vehicle ID " + id);
            ra.addFlashAttribute("msg", "Success: Photo removed.");
        } else {
            ra.addFlashAttribute("msg", "Error: Photo not found.");
        }
        return "redirect:/employee/vehicles/" + id + "/edit";
    }

    @PostMapping("/vehicles/{id}/delete")
    public String delete(@PathVariable Long id, HttpSession session, RedirectAttributes ra) {
        String result = vehicleService.removeVehicle(id);
        if (!result.startsWith("Error")) {
            activityLogService.log(employeeId(session), "Vehicle removed", "Removed vehicle ID " + id);
        }
        ra.addFlashAttribute("msg", result);
        return "redirect:/employee/vehicles";
    }

    // Upload every selected file and attach it to the vehicle
    private void saveImages(Long vehicleId, MultipartFile[] images) {
        for (MultipartFile file : images) {
            if (!file.isEmpty()) {
                String url = fileStorageService.saveFile(file);
                vehicleService.addImageToVehicle(vehicleId, url);
            }
        }
    }
}
