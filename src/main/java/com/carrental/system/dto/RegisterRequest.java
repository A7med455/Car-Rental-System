package com.carrental.system.dto;

import lombok.Data;
import java.time.LocalDate;

@Data
public class RegisterRequest {
    private String firstName;
    private String lastName;
    private String email;
    private String password;
    private String phoneNumber;
    private String nationalId;
    private LocalDate dateOfBirth;

    // Customer specific
    private String drivingLicenseNumber;
    private LocalDate licenseExpiryDate;
}