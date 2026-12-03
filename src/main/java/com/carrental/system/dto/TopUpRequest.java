package com.carrental.system.dto;

import lombok.Data;
import java.time.LocalDate;

@Data
public class TopUpRequest {
    private Double amount;

    // Fake card details
    private String cardNumber;
    private String cvv;
    private LocalDate expiryDate;
}