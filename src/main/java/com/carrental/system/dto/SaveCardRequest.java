package com.carrental.system.dto;

import lombok.Data;

@Data
public class SaveCardRequest {
    private String cardNumber;
    private String cvv;
    private String expiryDate;
}