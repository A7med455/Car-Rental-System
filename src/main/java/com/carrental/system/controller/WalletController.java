package com.carrental.system.controller;

import com.carrental.system.dto.TopUpRequest;
import com.carrental.system.model.Customer;
import com.carrental.system.repository.CustomerRepository;
import com.carrental.system.service.WalletService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/wallet")
@CrossOrigin(origins = "http://localhost:5173")
public class WalletController {

    @Autowired
    private WalletService walletService;

    @Autowired
    private CustomerRepository customerRepository;

    @PostMapping("/topup/{customerId}")
    public ResponseEntity<String> topUp(@PathVariable Long customerId, @RequestBody TopUpRequest request) {
        String response = walletService.topUpWallet(customerId, request);
        if (response.startsWith("Error")) {
            return ResponseEntity.badRequest().body(response);
        }
        return ResponseEntity.ok(response);
    }

    // NEW: Get Wallet Balance
    @GetMapping("/{customerId}")
    public ResponseEntity<?> getWallet(@PathVariable Long customerId) {
        Customer customer = customerRepository.findById(customerId).orElseThrow();
        return ResponseEntity.ok(customer.getWallet());
    }

    @PostMapping("/card/{customerId}")
    public ResponseEntity<String> saveCard(@PathVariable Long customerId, @RequestBody com.carrental.system.dto.SaveCardRequest request) {
        String response = walletService.saveCard(customerId, request);
        if (response.startsWith("Error")) return ResponseEntity.badRequest().body(response);
        return ResponseEntity.ok(response);
    }

    // Add this to fetch the saved card for the frontend
    @GetMapping("/card/{customerId}")
    public ResponseEntity<?> getSavedCard(@PathVariable Long customerId) {
        Customer customer = customerRepository.findById(customerId).orElseThrow();
        return ResponseEntity.ok(customer.getSavedCard());
    }
}