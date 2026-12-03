package com.carrental.system.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "wallet_transactions")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class WalletTransaction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long transactionId;

    private String type; // TOP_UP, PAYMENT, REFUND
    private Double amount;
    private LocalDateTime date;
    private String reference;
    private String status; // SUCCESS, FAILED

    @ManyToOne
    @JoinColumn(name = "wallet_id")
    private Wallet wallet;
}