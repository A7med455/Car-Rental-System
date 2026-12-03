package com.carrental.system.controller;

import com.carrental.system.model.ActivityLog;
import com.carrental.system.model.Employee;
import com.carrental.system.repository.CustomerRepository;
import com.carrental.system.repository.EmployeeRepository;
import com.carrental.system.service.AdminService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/admin")
public class AdminPageController {

    @Autowired
    private AdminService adminService;
    @Autowired
    private EmployeeRepository employeeRepository;
    @Autowired
    private CustomerRepository customerRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @GetMapping("/reports")
    public String reports(Model model) {
        model.addAttribute("report", adminService.generateReport());
        return "admin-reports";
    }

    @GetMapping("/users")
    public String users(Model model) {
        model.addAttribute("employees", employeeRepository.findAll());
        model.addAttribute("customers", customerRepository.findAll());
        return "admin-users";
    }

    @PostMapping("/users/employee")
    public String createEmployee(@RequestParam String firstName, @RequestParam String lastName,
                                 @RequestParam String email, @RequestParam String password,
                                 @RequestParam String phoneNumber, RedirectAttributes ra) {
        try {
            Employee employee = new Employee();
            employee.setFirstName(firstName);
            employee.setLastName(lastName);
            employee.setEmail(email);
            employee.setPasswordHash(passwordEncoder.encode(password));
            employee.setPhoneNumber(phoneNumber.isBlank() ? null : phoneNumber.trim());
            employee.setHireDate(LocalDate.now());
            adminService.createEmployee(employee);
            ra.addFlashAttribute("msg", "Success: Employee created.");
        } catch (Exception e) {
            ra.addFlashAttribute("msg", "Error: Could not create employee (email or phone may already exist).");
        }
        return "redirect:/admin/users";
    }

    // Edit employee (FR 15)
    @GetMapping("/users/employee/{id}/edit")
    public String editEmployeePage(@PathVariable Long id, Model model) {
        Employee employee = employeeRepository.findById(id).orElse(null);
        if (employee == null) return "redirect:/admin/users";
        model.addAttribute("employee", employee);
        return "admin-employee-edit";
    }

    @PostMapping("/users/employee/{id}/edit")
    public String editEmployee(@PathVariable Long id, @RequestParam String firstName, @RequestParam String lastName,
                               @RequestParam String phoneNumber, @RequestParam String newPassword,
                               RedirectAttributes ra) {
        try {
            ra.addFlashAttribute("msg", adminService.updateEmployee(id, firstName, lastName, phoneNumber, newPassword));
        } catch (Exception e) {
            ra.addFlashAttribute("msg", "Error: Could not update employee (phone may already exist).");
        }
        return "redirect:/admin/users";
    }

    @PostMapping("/users/employee/{id}/activate")
    public String activate(@PathVariable Long id, RedirectAttributes ra) {
        ra.addFlashAttribute("msg", adminService.activateEmployee(id));
        return "redirect:/admin/users";
    }

    @PostMapping("/users/employee/{id}/deactivate")
    public String deactivate(@PathVariable Long id, RedirectAttributes ra) {
        ra.addFlashAttribute("msg", adminService.deactivateEmployee(id));
        return "redirect:/admin/users";
    }

    @PostMapping("/users/customer/{id}/status")
    public String customerStatus(@PathVariable Long id, @RequestParam String status, RedirectAttributes ra) {
        ra.addFlashAttribute("msg", adminService.toggleCustomerStatus(id, status));
        return "redirect:/admin/users";
    }

    @GetMapping("/logs")
    public String logs(Model model) {
        List<ActivityLog> logs = new ArrayList<>(adminService.getAllLogs());
        logs.sort((a, b) -> b.getTimestamp().compareTo(a.getTimestamp())); // newest first
        model.addAttribute("logs", logs);
        return "admin-logs";
    }
}
