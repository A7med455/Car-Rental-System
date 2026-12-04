package com.carrental.system.controller;

import com.carrental.system.dto.LoginRequest;
import com.carrental.system.dto.RegisterRequest;
import com.carrental.system.model.Person;
import com.carrental.system.service.AuthService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
public class AuthController {

    @Autowired
    private AuthService authService;

    @GetMapping("/")
    public String root() {
        return "redirect:/login";
    }

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    @PostMapping("/login")
    public String login(@RequestParam String email, @RequestParam String password,
                        HttpSession session, Model model) {
        try {
            LoginRequest request = new LoginRequest();
            request.setEmail(email);
            request.setPassword(password);
            Person person = authService.login(request);

            session.setAttribute("user", person); // this is how we remember who is logged in

            if (person.getRole().equals("ADMIN")) return "redirect:/admin/reports";
            if (person.getRole().equals("EMPLOYEE")) return "redirect:/employee/reservations";
            return "redirect:/customer/home";
        } catch (RuntimeException e) {
            model.addAttribute("error", e.getMessage());
            return "login";
        }
    }

    @GetMapping("/register")
    public String registerPage() {
        return "register";
    }

    @PostMapping("/register")
    public String register(@RequestParam String firstName, @RequestParam String lastName,
                           @RequestParam String email, @RequestParam String password,
                           @RequestParam String phoneNumber, @RequestParam String nationalId,
                           @RequestParam String dateOfBirth, @RequestParam String drivingLicenseNumber,
                           @RequestParam String licenseExpiryDate,
                           Model model, RedirectAttributes ra) {
        try {
            RegisterRequest request = new RegisterRequest();
            request.setFirstName(firstName);
            request.setLastName(lastName);
            request.setEmail(email);
            request.setPassword(password);
            request.setPhoneNumber(phoneNumber);
            request.setNationalId(nationalId);
            request.setDateOfBirth(LocalDate.parse(dateOfBirth));
            request.setDrivingLicenseNumber(drivingLicenseNumber);
            request.setLicenseExpiryDate(LocalDate.parse(licenseExpiryDate));

            String result = authService.registerCustomer(request);
            if (result.startsWith("Error")) {
                model.addAttribute("error", result);
                return "register";
            }
            ra.addFlashAttribute("msg", result + " Please log in.");
            return "redirect:/login";
        } catch (Exception e) {
            model.addAttribute("error", "Error: Could not register. Please check that all fields are filled correctly.");
            return "register";
        }
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/login";
    }
}
