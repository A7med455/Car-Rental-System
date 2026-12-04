package com.carrental.system.service;

import com.carrental.system.dto.SaveCardRequest;
import com.carrental.system.dto.TopUpRequest;
import com.carrental.system.model.*;
import com.carrental.system.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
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

        if (!request.getCardNumber().matches("\\d{16}") || !request.getCvv().matches("\\d{3}")) {
            return "Error: Invalid card details (16 digits and a 3-digit CVV).";
        }

        // The token is a hash of the card number, so we can detect the same card
        // on two accounts without ever storing the real number
        String token = hashCard(request.getCardNumber());
        for (SavedCard other : savedCardRepository.findAllByCardToken(token)) {
            if (customer.getSavedCard() == null || !other.getCardId().equals(customer.getSavedCard().getCardId())) {
                return "Error: This card is already linked to another account.";
            }
        }

        // Re-use the customer's current card row (if any) so no old cards are left behind
        SavedCard card = customer.getSavedCard() != null ? customer.getSavedCard() : new SavedCard();
        card.setCardToken(token);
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

    // SHA-256 of the card number (never store the real number: NFR 10)
    private String hashCard(String cardNumber) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(("crms-card:" + cardNumber).getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : bytes) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (Exception e) {
            throw new RuntimeException("Could not process card.");
        }
    }
}
