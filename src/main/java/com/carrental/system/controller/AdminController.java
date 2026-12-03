package com.carrental.system.controller;

import com.carrental.system.model.ActivityLog;
import com.carrental.system.model.Employee;
import com.carrental.system.service.AdminService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@CrossOrigin(origins = "http://localhost:5173")
public class AdminController {

    @Autowired
    private AdminService adminService;

    @PostMapping("/employees")
    public ResponseEntity<Employee> createEmployee(@RequestBody Employee employee) {
        return ResponseEntity.ok(adminService.createEmployee(employee));
    }

    @PutMapping("/employees/{id}/deactivate")
    public ResponseEntity<String> deactivateEmployee(@PathVariable Long id) {
        return ResponseEntity.ok(adminService.deactivateEmployee(id));
    }

    @PutMapping("/customers/{id}/status")
    public ResponseEntity<String> toggleCustomerStatus(@PathVariable Long id, @RequestParam String status) {
        return ResponseEntity.ok(adminService.toggleCustomerStatus(id, status));
    }

    @GetMapping("/logs")
    public ResponseEntity<List<ActivityLog>> getLogs() {
        return ResponseEntity.ok(adminService.getAllLogs());
    }

    @GetMapping("/reports")
    public ResponseEntity<Map<String, Object>> getReport() {
        return ResponseEntity.ok(adminService.generateReport());
    }
}