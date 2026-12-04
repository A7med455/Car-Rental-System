package com.carrental.system.service;

import com.carrental.system.dto.LoginRequest;
import com.carrental.system.dto.ProfileUpdateDto;
import com.carrental.system.dto.RegisterRequest;
import com.carrental.system.model.Customer;
import com.carrental.system.model.Person;
import com.carrental.system.model.Wallet;
import com.carrental.system.repository.CustomerRepository;
import com.carrental.system.repository.PersonRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.util.Optional;

@Service
public class AuthService {

    @Autowired
    private PersonRepository personRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    public String registerCustomer(RegisterRequest request) {
        // 1. Check if email exists
        if (personRepository.findByEmail(request.getEmail()).isPresent()) {
            return "Error: Email is already in use!";
        }

        // Check if phone number exists
        if (personRepository.findByPhoneNumber(request.getPhoneNumber()).isPresent()) {
            return "Error: Phone number is already in use!";
        }

        // National ID must be 14 digits (Egyptian national ID)
        if (request.getNationalId() == null || !request.getNationalId().matches("\\d{14}")) {
            return "Error: National ID must be exactly 14 digits.";
        }

        if (personRepository.existsByNationalId(request.getNationalId())) {
            return "Error: This National ID is already registered.";
        }

        // The same driving license cannot be used by two accounts
        if (customerRepository.existsByDrivingLicenseNumber(request.getDrivingLicenseNumber())) {
            return "Error: This driving license is already registered to another account.";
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

        // The password is saved hashed (BCrypt), never as plain text
        customer.setPasswordHash(passwordEncoder.encode(request.getPassword()));

        customer.setPhoneNumber(request.getPhoneNumber());
        customer.setNationalId(request.getNationalId());
        customer.setDateOfBirth(request.getDateOfBirth());
        customer.setRole("CUSTOMER");
        customer.setStatus("ACTIVE");
        customer.setRegistrationDate(LocalDate.now());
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

    public Person login(LoginRequest request) {
        Optional<Person> personOpt = personRepository.findByEmail(request.getEmail());

        if (personOpt.isEmpty()) {
            throw new RuntimeException("User not found.");
        }

        Person person = personOpt.get();

        if (person.getStatus().equals("BLOCKED") || person.getStatus().equals("DEACTIVATED")) {
            throw new RuntimeException("Account is blocked or deactivated.");
        }

        String stored = person.getPasswordHash();
        if (stored.startsWith("$2")) {
            // already a BCrypt hash
            if (!passwordEncoder.matches(request.getPassword(), stored)) {
                throw new RuntimeException("Invalid credentials.");
            }
        } else {
            // old account with a plain-text password: check it, then upgrade it to a hash
            if (!stored.equals(request.getPassword())) {
                throw new RuntimeException("Invalid credentials.");
            }
            person.setPasswordHash(passwordEncoder.encode(request.getPassword()));
            personRepository.save(person);
        }

        return person;
    }

    public Person updateProfile(Long id, ProfileUpdateDto dto) {
        Person person = personRepository.findById(id).orElseThrow(() -> new RuntimeException("User not found"));
        person.setFirstName(dto.getFirstName());
        person.setLastName(dto.getLastName());
        person.setPhoneNumber(dto.getPhoneNumber());
        return personRepository.save(person);
    }

    // FR 3: change password (needs the current password)
    public String changePassword(Long id, String currentPassword, String newPassword) {
        Person person = personRepository.findById(id).orElseThrow(() -> new RuntimeException("User not found"));
        String stored = person.getPasswordHash();

        boolean correct;
        if (stored.startsWith("$2")) {
            correct = passwordEncoder.matches(currentPassword, stored);
        } else {
            correct = stored.equals(currentPassword); // old plain-text account
        }
        if (!correct) {
            return "Error: Current password is wrong.";
        }
        if (newPassword == null || newPassword.length() < 6) {
            return "Error: New password must be at least 6 characters.";
        }

        person.setPasswordHash(passwordEncoder.encode(newPassword));
        personRepository.save(person);
        return "Success: Password changed.";
    }

    // FR 3: update driving license details (customers only)
    public String updateLicense(Long id, String licenseNumber, LocalDate expiryDate) {
        Person person = personRepository.findById(id).orElseThrow(() -> new RuntimeException("User not found"));
        if (!(person instanceof Customer customer)) {
            return "Error: Only customers have a driving license.";
        }
        if (expiryDate.isBefore(LocalDate.now())) {
            return "Error: Your driving license is expired.";
        }
        if (customerRepository.existsByDrivingLicenseNumberAndIdNot(licenseNumber, id)) {
            return "Error: This driving license is already registered to another account.";
        }
        customer.setDrivingLicenseNumber(licenseNumber);
        customer.setLicenseExpiryDate(expiryDate);
        personRepository.save(customer);
        return "Success: License details updated.";
    }
}
