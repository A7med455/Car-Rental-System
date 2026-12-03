package com.carrental.system.service;

import com.carrental.system.dto.SaveCardRequest;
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

    @Autowired
    private SavedCardRepository savedCardRepository;

    // Save a card to the customer's profile
    @Transactional
    public String saveCard(Long customerId, SaveCardRequest request) {
        Customer customer = customerRepository.findById(customerId).orElseThrow();

        if (request.getCardNumber().length() != 16 || request.getCvv().length() != 3) {
            return "Error: Invalid card details.";
        }

        SavedCard card = new SavedCard();
        card.setCardToken("TOKEN-" + System.currentTimeMillis());
        card.setLast4Digits(request.getCardNumber().substring(12));
        // We can parse expiryDate here if needed, but keeping it simple
        savedCardRepository.save(card);

        customer.setSavedCard(card);
        customerRepository.save(customer);

        return "Card saved successfully!";
    }

    @Transactional
    public String topUpWallet(Long customerId, TopUpRequest request) {
        Customer customer = customerRepository.findById(customerId).orElseThrow();
        Wallet wallet = customer.getWallet();

        // If they have a saved card, we don't need to validate the card details again
        if (customer.getSavedCard() == null) {
            if (request.getCardNumber().length() != 16 || request.getCvv().length() != 3) {
                return "Error: Invalid card details. Please save a card first.";
            }
        }

        // Add funds
        wallet.setBalance(wallet.getBalance() + request.getAmount());
        walletRepository.save(wallet);

        // Record transaction
        WalletTransaction tx = new WalletTransaction();
        tx.setType("TOP_UP");
        tx.setAmount(request.getAmount());
        tx.setDate(LocalDateTime.now());
        tx.setReference("TXN-" + System.currentTimeMillis());
        tx.setStatus("SUCCESS");
        tx.setWallet(wallet);
        transactionRepository.save(tx);

        return "Success: Topped up $" + request.getAmount();
    }
}