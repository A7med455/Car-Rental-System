package com.carrental.system.controller;

import com.carrental.system.dto.ReservationRequestDto;
import com.carrental.system.dto.SaveCardRequest;
import com.carrental.system.dto.TopUpRequest;
import com.carrental.system.model.Customer;
import com.carrental.system.model.Person;
import com.carrental.system.model.Vehicle;
import com.carrental.system.model.WalletTransaction;
import com.carrental.system.repository.CustomerRepository;
import com.carrental.system.repository.VehicleRepository;
import com.carrental.system.service.ReservationService;
import com.carrental.system.service.VehicleService;
import com.carrental.system.service.WalletService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/customer")
public class CustomerController {

    @Autowired
    private VehicleService vehicleService;
    @Autowired
    private VehicleRepository vehicleRepository;
    @Autowired
    private ReservationService reservationService;
    @Autowired
    private WalletService walletService;
    @Autowired
    private CustomerRepository customerRepository;

    // Home page: list of cars + search bar (?q=toyota)
    @GetMapping("/home")
    public String home(@RequestParam(required = false) String q, Model model) {
        List<Vehicle> result = new ArrayList<>();
        for (Vehicle v : vehicleService.getAllVehicles()) {
            if (q == null || q.isBlank() || matches(v, q)) {
                result.add(v);
            }
        }
        model.addAttribute("vehicles", result);
        model.addAttribute("q", q);
        return "customer-home";
    }

    // Search in brand, model, type, color and year
    private boolean matches(Vehicle v, String q) {
        String text = (v.getBrand() + " " + v.getModel() + " " + v.getType() + " "
                + v.getColor() + " " + v.getYear()).toLowerCase();
        return text.contains(q.trim().toLowerCase());
    }

    // Car details page: photos + info + reserve form
    @GetMapping("/vehicles/{id}")
    public String details(@PathVariable Long id, Model model) {
        Vehicle vehicle = vehicleRepository.findById(id).orElse(null);
        if (vehicle == null) return "redirect:/customer/home";
        model.addAttribute("vehicle", vehicle);
        model.addAttribute("today", LocalDate.now());
        return "vehicle-details";
    }

    @PostMapping("/reserve")
    public String reserve(@RequestParam Long vehicleId, @RequestParam String startDate,
                          @RequestParam String endDate, HttpSession session, RedirectAttributes ra) {
        Person user = (Person) session.getAttribute("user");
        LocalDate start = LocalDate.parse(startDate);
        LocalDate end = LocalDate.parse(endDate);

        if (start.isBefore(LocalDate.now()) || end.isBefore(start)) {
            ra.addFlashAttribute("msg", "Error: Please choose valid dates.");
            return "redirect:/customer/vehicles/" + vehicleId;
        }

        ReservationRequestDto dto = new ReservationRequestDto();
        dto.setCustomerId(user.getId());
        dto.setVehicleId(vehicleId);
        dto.setStartDate(start);
        dto.setEndDate(end);

        String result = reservationService.createReservation(dto);
        ra.addFlashAttribute("msg", result);
        if (result.startsWith("Error")) return "redirect:/customer/vehicles/" + vehicleId;
        return "redirect:/customer/reservations";
    }

    @GetMapping("/reservations")
    public String reservations(HttpSession session, Model model) {
        Person user = (Person) session.getAttribute("user");
        model.addAttribute("reservations", reservationService.getCustomerReservations(user.getId()));
        return "my-reservations";
    }

    @PostMapping("/reservations/{id}/pay")
    public String pay(@PathVariable Long id, RedirectAttributes ra) {
        ra.addFlashAttribute("msg", reservationService.payForReservation(id));
        return "redirect:/customer/reservations";
    }

    // Customer asks to cancel a confirmed reservation (an employee approves it later)
    @PostMapping("/reservations/{id}/cancel")
    public String requestCancel(@PathVariable Long id, HttpSession session, RedirectAttributes ra) {
        Person user = (Person) session.getAttribute("user");
        ra.addFlashAttribute("msg", reservationService.requestCancellation(id, user.getId()));
        return "redirect:/customer/reservations";
    }

    @GetMapping("/wallet")
    public String wallet(HttpSession session, Model model) {
        Person user = (Person) session.getAttribute("user");
        model.addAttribute("customer", customerRepository.findById(user.getId()).orElseThrow());
        return "wallet";
    }

    // Receipt of one successful wallet transaction (FR 29). Only the owner can open it
    @GetMapping("/receipts/{id}")
    public String receipt(@PathVariable Long id, HttpSession session, Model model) {
        Person user = (Person) session.getAttribute("user");
        Customer customer = customerRepository.findById(user.getId()).orElseThrow();

        WalletTransaction found = null;
        if (customer.getWallet() != null && customer.getWallet().getTransactions() != null) {
            for (WalletTransaction t : customer.getWallet().getTransactions()) {
                if (t.getTransactionId().equals(id)) found = t;
            }
        }
        if (found == null || !"SUCCESS".equals(found.getStatus())) {
            return "redirect:/customer/wallet";
        }
        model.addAttribute("tx", found);
        model.addAttribute("customer", customer);
        return "receipt";
    }

    @PostMapping("/wallet/topup")
    public String topUp(@RequestParam Double amount, HttpSession session, RedirectAttributes ra) {
        Person user = (Person) session.getAttribute("user");
        Customer customer = customerRepository.findById(user.getId()).orElseThrow();

        if (customer.getSavedCard() == null) {
            ra.addFlashAttribute("msg", "Error: Please save a card first.");
        } else if (amount == null || amount <= 0) {
            ra.addFlashAttribute("msg", "Error: Amount must be more than 0.");
        } else {
            TopUpRequest request = new TopUpRequest();
            request.setAmount(amount);
            ra.addFlashAttribute("msg", walletService.topUpWallet(customer.getId(), request));
        }
        return "redirect:/customer/wallet";
    }

    @PostMapping("/wallet/card")
    public String saveCard(@RequestParam String cardNumber, @RequestParam String expiryDate,
                           @RequestParam String cvv, HttpSession session, RedirectAttributes ra) {
        Person user = (Person) session.getAttribute("user");
        SaveCardRequest request = new SaveCardRequest();
        request.setCardNumber(cardNumber.replace(" ", ""));
        request.setExpiryDate(expiryDate);
        request.setCvv(cvv);
        ra.addFlashAttribute("msg", walletService.saveCard(user.getId(), request));
        return "redirect:/customer/wallet";
    }
}
