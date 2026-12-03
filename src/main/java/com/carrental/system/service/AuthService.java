package com.carrental.system.service;

import com.carrental.system.dto.LoginRequest;
import com.carrental.system.dto.RegisterRequest;
import com.carrental.system.model.Customer;
import com.carrental.system.model.Person;
import com.carrental.system.model.Wallet;
import com.carrental.system.repository.PersonRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.util.Optional;

@Service
public class AuthService {

    @Autowired
    private PersonRepository personRepository;

    public String registerCustomer(RegisterRequest request) {
        // 1. Check if email exists
        if (personRepository.findByEmail(request.getEmail()).isPresent()) {
            return "Error: Email is already in use!";
        }

        // 2. Check Eligibility (FR 23) - Age >= 21
        if (request.getDateOfBirth().plusYears(21).isAfter(LocalDate.now())) {
            return "Error: You must be at least 21 years old to register.";
        }

        // 3. Check Eligibility - License valid
        if (request.getLicenseExpiryDate().isBefore(LocalDate.now())) {
            return "Error: Your driving license is expired.";
        }

        // 4. Create Customer
        Customer customer = new Customer();
        customer.setFirstName(request.getFirstName());
        customer.setLastName(request.getLastName());
        customer.setEmail(request.getEmail());

        // Note: In a real app, hash the password!
        // We will add Spring Security hashing soon, for now, save as plain text for testing.
        customer.setPasswordHash(request.getPassword());

        customer.setPhoneNumber(request.getPhoneNumber());
        customer.setNationalId(request.getNationalId());
        customer.setDateOfBirth(request.getDateOfBirth());
        customer.setRole("CUSTOMER");
        customer.setStatus("ACTIVE");
        customer.setDrivingLicenseNumber(request.getDrivingLicenseNumber());
        customer.setLicenseExpiryDate(request.getLicenseExpiryDate());

        // 5. Create a Wallet for the customer with 0 balance
        Wallet wallet = new Wallet();
        wallet.setBalance(0.0);
        customer.setWallet(wallet);

        // Save to DB
        personRepository.save(customer);
        return "Customer registered successfully!";
    }

    public String login(LoginRequest request) {
        Optional<Person> personOpt = personRepository.findByEmail(request.getEmail());

        if (personOpt.isEmpty()) {
            return "Error: User not found.";
        }

        Person person = personOpt.get();

        if (person.getStatus().equals("BLOCKED") || person.getStatus().equals("DEACTIVATED")) {
            return "Error: Account is blocked or deactivated.";
        }

        if (!person.getPasswordHash().equals(request.getPassword())) {
            return "Error: Invalid credentials.";
        }

        return "Login successful! Role: " + person.getRole();
    }
}