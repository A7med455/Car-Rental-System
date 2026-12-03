package com.carrental.system;

import com.carrental.system.model.Administrator;
import com.carrental.system.repository.AdminRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class SystemApplication {

    public static void main(String[] args) {
        SpringApplication.run(SystemApplication.class, args);
    }

    // This automatically creates an Admin account when the app starts
    @Bean
    CommandLineRunner initDatabase(AdminRepository adminRepository) {
        return args -> {
            if (adminRepository.count() == 0) {
                Administrator admin = new Administrator();
                admin.setFirstName("Super");
                admin.setLastName("Admin");
                admin.setEmail("admin@carrental.com");
                admin.setPasswordHash("admin123");
                admin.setRole("ADMIN");
                admin.setStatus("ACTIVE");
                adminRepository.save(admin);
                System.out.println("✅ DEFAULT ADMIN CREATED: admin@carrental.com / admin123");
            }
        };
    }
}