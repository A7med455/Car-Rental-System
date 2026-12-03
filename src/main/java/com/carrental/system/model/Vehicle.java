package com.carrental.system.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Entity
@Table(name = "vehicles")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Vehicle {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long vehicleId;

    @Column(unique = true, nullable = false)
    private String plateNumber;

    private String brand;
    private String model;
    private int year;
    private String type;
    private String color;
    private int seats;
    private Double dailyRate;
    private String status; // AVAILABLE, RETIRED
    private String imageUrl;
}