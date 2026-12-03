package com.carrental.system.controller;

import com.carrental.system.dto.TopUpRequest;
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

    // For now, we pass the customerId in the URL. Later, we will extract it from the login token.
    @PostMapping("/topup/{customerId}")
    public ResponseEntity<String> topUp(@PathVariable Long customerId, @RequestBody TopUpRequest request) {
        String response = walletService.topUpWallet(customerId, request);
        if (response.startsWith("Error")) {
            return ResponseEntity.badRequest().body(response);
        }
        return ResponseEntity.ok(response);
    }
}