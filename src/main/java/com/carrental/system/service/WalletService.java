package com.carrental.system.service;

import com.carrental.system.dto.TopUpRequest;
import com.carrental.system.model.*;
import com.carrental.system.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;

@Service
public class WalletService {

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private WalletTransactionRepository transactionRepository;

    @Transactional
    public String topUpWallet(Long customerId, TopUpRequest request) {
        Customer customer = customerRepository.findById(customerId).orElseThrow();
        Wallet wallet = customer.getWallet();

        // 1. Fake Gateway Validation (FR 25)
        if (request.getCardNumber().length() != 16 || request.getCvv().length() != 3) {
            return "Error: Invalid card details.";
        }

        // 2. Add funds to wallet
        wallet.setBalance(wallet.getBalance() + request.getAmount());
        walletRepository.save(wallet);

        // 3. Record the transaction (FR 30)
        WalletTransaction tx = new WalletTransaction();
        tx.setType("TOP_UP");
        tx.setAmount(request.getAmount());
        tx.setDate(LocalDateTime.now());
        tx.setReference("TXN-" + System.currentTimeMillis()); // Fake ref
        tx.setStatus("SUCCESS");
        tx.setWallet(wallet);
        transactionRepository.save(tx);

        return "Success: Topped up $" + request.getAmount();
    }
}