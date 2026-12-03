package com.carrental.system.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDate;

@Entity
@Table(name = "persons")
@Inheritance(strategy = InheritanceType.JOINED)
@Data
@NoArgsConstructor
@AllArgsConstructor
public abstract class Person {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String firstName;
    private String lastName;

    @Column(unique = true, nullable = false)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    private String phoneNumber;

    @Column(unique = true)
    private String nationalId;

    private LocalDate dateOfBirth;

    private String role; // CUSTOMER, EMPLOYEE, ADMIN
    private String status; // ACTIVE, BLOCKED, DEACTIVATED
}