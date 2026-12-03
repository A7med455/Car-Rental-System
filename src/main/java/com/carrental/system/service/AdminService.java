package com.carrental.system.service;

import com.carrental.system.model.*;
import com.carrental.system.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminService {

    @Autowired
    private EmployeeRepository employeeRepository;
    @Autowired
    private CustomerRepository customerRepository;
    @Autowired
    private ActivityLogRepository activityLogRepository;
    @Autowired
    private ReservationRepository reservationRepository;

    // Create Employee (FR 15)
    public Employee createEmployee(Employee employee) {
        employee.setRole("EMPLOYEE");
        employee.setStatus("ACTIVE");
        // For now, saving plain password. We will hash it with Security later.
        return employeeRepository.save(employee);
    }

    // Deactivate Employee (FR 15)
    public String deactivateEmployee(Long id) {
        Employee employee = employeeRepository.findById(id).orElseThrow();
        employee.setStatus("DEACTIVATED");
        employeeRepository.save(employee);
        return "Success: Employee deactivated.";
    }

    // Block/Unblock Customer (FR 33)
    public String toggleCustomerStatus(Long id, String status) {
        Customer customer = customerRepository.findById(id).orElseThrow();
        customer.setStatus(status); // "BLOCKED" or "ACTIVE"
        customerRepository.save(customer);
        return "Success: Customer status changed to " + status;
    }

    // View Activity Logs (FR 18)
    public List<ActivityLog> getAllLogs() {
        return activityLogRepository.findAll();
    }

    // Generate Business Report (FR 16)
    public Map<String, Object> generateReport() {
        List<Reservation> allReservations = reservationRepository.findAll();

        double totalRevenue = 0;
        long confirmedCount = 0;

        for (Reservation r : allReservations) {
            if (r.getStatus().equals("CONFIRMED")) {
                totalRevenue += r.getTotalCost();
                confirmedCount++;
            }
        }

        Map<String, Object> report = new HashMap<>();
        report.put("totalReservations", allReservations.size());
        report.put("confirmedReservations", confirmedCount);
        report.put("totalRevenue", totalRevenue);
        report.put("totalCustomers", customerRepository.count());
        report.put("totalEmployees", employeeRepository.count());

        return report;
    }
}