package com.carrental.system.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDate;

@Entity
@Table(name = "customers")
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class Customer extends Person {

    private String drivingLicenseNumber;
    private LocalDate licenseExpiryDate;
    private Double rating; // 1-5, given by employees (FR 10). null = not rated yet

    // Composition: Customer owns the Wallet and SavedCard
    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "wallet_id", referencedColumnName = "walletId")
    private Wallet wallet;

    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "saved_card_id", referencedColumnName = "cardId")
    private SavedCard savedCard;
}