package com.carrental.system.repository;

import com.carrental.system.model.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CustomerRepository extends JpaRepository<Customer, Long> {
    boolean existsByDrivingLicenseNumber(String drivingLicenseNumber);
    boolean existsByDrivingLicenseNumberAndIdNot(String drivingLicenseNumber, Long id);
}