package com.carrental.system.service;

import com.carrental.system.model.*;
import com.carrental.system.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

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
    @Autowired
    private VehicleRepository vehicleRepository;
    @Autowired
    private WalletTransactionRepository transactionRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    // Create Employee (FR 15)
    public Employee createEmployee(Employee employee) {
        employee.setRole("EMPLOYEE");
        employee.setStatus("ACTIVE");
        return employeeRepository.save(employee);
    }

    // Modify Employee (FR 15). A blank password means "keep the old one"
    public String updateEmployee(Long id, String firstName, String lastName, String phoneNumber, String newPassword) {
        Employee employee = employeeRepository.findById(id).orElseThrow();
        employee.setFirstName(firstName);
        employee.setLastName(lastName);
        employee.setPhoneNumber(phoneNumber == null || phoneNumber.isBlank() ? null : phoneNumber.trim());
        if (newPassword != null && !newPassword.isBlank()) {
            employee.setPasswordHash(passwordEncoder.encode(newPassword));
        }
        employeeRepository.save(employee);
        return "Success: Employee updated.";
    }

    // Deactivate Employee (FR 15)
    public String deactivateEmployee(Long id) {
        Employee employee = employeeRepository.findById(id).orElseThrow();
        employee.setStatus("DEACTIVATED");
        employeeRepository.save(employee);
        return "Success: Employee deactivated.";
    }

    // Activate Employee again (FR 15)
    public String activateEmployee(Long id) {
        Employee employee = employeeRepository.findById(id).orElseThrow();
        employee.setStatus("ACTIVE");
        employeeRepository.save(employee);
        return "Success: Employee activated.";
    }

    // Block/Unblock Customer (FR 32)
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

    // Generate Business Report (FR 16): profit, vehicle utilization, employee performance
    public Map<String, Object> generateReport() {
        List<Reservation> all = reservationRepository.findAll();
        Map<String, Object> report = new HashMap<>();

        // 1. Reservations by status
        Map<String, Long> statusCounts = new TreeMap<>();
        for (Reservation r : all) {
            statusCounts.merge(r.getStatus(), 1L, Long::sum);
        }

        // 2. Profit: payments minus refunds (top-ups are not income)
        double payments = 0, refunds = 0;
        for (WalletTransaction t : transactionRepository.findAll()) {
            if (!"SUCCESS".equals(t.getStatus())) continue;
            if ("PAYMENT".equals(t.getType())) payments += t.getAmount();
            if ("REFUND".equals(t.getType())) refunds += t.getAmount();
        }

        // 3. Vehicle utilization over the last 30 days
        LocalDate today = LocalDate.now();
        LocalDate from = today.minusDays(29);
        List<Map<String, Object>> vehicleRows = new ArrayList<>();
        for (Vehicle v : vehicleRepository.findAll()) {
            long rentedDays = 0;
            int bookings = 0;
            double bookedValue = 0;
            for (Reservation r : all) {
                if (r.getVehicle() == null || !r.getVehicle().getVehicleId().equals(v.getVehicleId())) continue;
                if (!"CONFIRMED".equals(r.getStatus()) && !"CANCEL_REQUESTED".equals(r.getStatus())) continue;
                bookings++;
                bookedValue += r.getTotalCost();
                LocalDate start = r.getStartDate().isBefore(from) ? from : r.getStartDate();
                LocalDate end = r.getEndDate().isAfter(today) ? today : r.getEndDate();
                if (!end.isBefore(start)) rentedDays += ChronoUnit.DAYS.between(start, end) + 1;
            }
            if (rentedDays > 30) rentedDays = 30;

            Map<String, Object> row = new HashMap<>();
            row.put("name", v.getBrand() + " " + v.getModel());
            row.put("plate", v.getPlateNumber());
            row.put("rentedDays", rentedDays);
            row.put("utilization", rentedDays * 100.0 / 30);
            row.put("bookings", bookings);
            row.put("bookedValue", bookedValue);
            vehicleRows.add(row);
        }

        // 4. Employee performance: count the actions saved in the activity log
        List<ActivityLog> logs = activityLogRepository.findAll();
        List<Map<String, Object>> employeeRows = new ArrayList<>();
        for (Employee e : employeeRepository.findAll()) {
            int total = 0, approved = 0, rejected = 0, cancellations = 0, vehicleChanges = 0;
            for (ActivityLog l : logs) {
                if (l.getEmployee() == null || !l.getEmployee().getId().equals(e.getId())) continue;
                total++;
                String a = l.getAction();
                if ("Reservation APPROVED".equals(a)) approved++;
                if ("Reservation REJECTED".equals(a)) rejected++;
                if ("Cancellation approved".equals(a)) cancellations++;
                if (a.startsWith("Vehicle")) vehicleChanges++;
            }
            Map<String, Object> row = new HashMap<>();
            row.put("name", e.getFirstName() + " " + e.getLastName());
            row.put("status", e.getStatus());
            row.put("total", total);
            row.put("approved", approved);
            row.put("rejected", rejected);
            row.put("cancellations", cancellations);
            row.put("vehicleChanges", vehicleChanges);
            employeeRows.add(row);
        }

        report.put("generatedOn", today);
        report.put("totalReservations", all.size());
        report.put("statusCounts", statusCounts);
        report.put("totalPayments", payments);
        report.put("totalRefunds", refunds);
        report.put("netProfit", payments - refunds);
        report.put("totalCustomers", customerRepository.count());
        report.put("totalEmployees", employeeRepository.count());
        report.put("totalVehicles", vehicleRepository.count());
        report.put("vehicleRows", vehicleRows);
        report.put("employeeRows", employeeRows);
        return report;
    }
}
