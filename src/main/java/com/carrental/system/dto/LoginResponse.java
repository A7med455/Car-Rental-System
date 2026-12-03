package com.carrental.system.dto;

import lombok.Data;

@Data
public class LoginResponse {
    private Long id;
    private String firstName;
    private String lastName;
    private String email;
    private String role;
    private String phoneNumber;
    private String status;
}