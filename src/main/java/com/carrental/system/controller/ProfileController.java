package com.carrental.system.controller;

import com.carrental.system.dto.ProfileUpdateDto;
import com.carrental.system.model.Person;
import com.carrental.system.repository.PersonRepository;
import com.carrental.system.service.AuthService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

// One profile page used by all three roles
@Controller
public class ProfileController {

    @Autowired
    private AuthService authService;
    @Autowired
    private PersonRepository personRepository;

    @GetMapping({"/customer/profile", "/employee/profile", "/admin/profile"})
    public String profile(HttpSession session, Model model) {
        Person user = (Person) session.getAttribute("user");
        model.addAttribute("person", personRepository.findById(user.getId()).orElseThrow());
        model.addAttribute("role", user.getRole().toLowerCase());
        return "profile";
    }

    @PostMapping({"/customer/profile", "/employee/profile", "/admin/profile"})
    public String save(@RequestParam String firstName, @RequestParam String lastName,
                       @RequestParam String phoneNumber, HttpSession session, RedirectAttributes ra) {
        Person user = (Person) session.getAttribute("user");
        try {
            ProfileUpdateDto dto = new ProfileUpdateDto();
            dto.setFirstName(firstName);
            dto.setLastName(lastName);
            // phone must be unique, so an empty phone is saved as null
            dto.setPhoneNumber(phoneNumber.isBlank() ? null : phoneNumber.trim());

            Person updated = authService.updateProfile(user.getId(), dto);
            session.setAttribute("user", updated); // refresh the name shown in the header
            ra.addFlashAttribute("msg", "Success: Profile updated.");
        } catch (Exception e) {
            ra.addFlashAttribute("msg", "Error: Could not update profile (phone may already be used).");
        }
        return "redirect:/" + user.getRole().toLowerCase() + "/profile";
    }

    @PostMapping({"/customer/profile/password", "/employee/profile/password", "/admin/profile/password"})
    public String changePassword(@RequestParam String currentPassword, @RequestParam String newPassword,
                                 HttpSession session, RedirectAttributes ra) {
        Person user = (Person) session.getAttribute("user");
        ra.addFlashAttribute("msg", authService.changePassword(user.getId(), currentPassword, newPassword));
        return "redirect:/" + user.getRole().toLowerCase() + "/profile";
    }

    @PostMapping("/customer/profile/license")
    public String updateLicense(@RequestParam String drivingLicenseNumber, @RequestParam String licenseExpiryDate,
                                HttpSession session, RedirectAttributes ra) {
        Person user = (Person) session.getAttribute("user");
        try {
            ra.addFlashAttribute("msg", authService.updateLicense(user.getId(), drivingLicenseNumber,
                    LocalDate.parse(licenseExpiryDate)));
        } catch (Exception e) {
            ra.addFlashAttribute("msg", "Error: Could not update license details.");
        }
        return "redirect:/customer/profile";
    }
}
