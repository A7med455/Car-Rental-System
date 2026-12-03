package com.carrental.system.dto;

import lombok.Data;
import java.time.LocalDate;

@Data
public class ReservationRequestDto {
    private Long customerId; // For now, we pass this manually. Later, we get it from the login token.
    private Long vehicleId;
    private LocalDate startDate;
    private LocalDate endDate;
}