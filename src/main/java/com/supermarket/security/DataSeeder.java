package com.supermarket.security;

import com.supermarket.model.AppUser;
import com.supermarket.model.Counter;
import com.supermarket.model.UserRole;
import com.supermarket.repository.AppUserRepository;
import com.supermarket.repository.CounterRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataSeeder {

    @Bean
    public ApplicationRunner seedDefaultUsersAndCounters(
            AppUserRepository userRepository,
            CounterRepository counterRepository,
            PasswordEncoder passwordEncoder) {
        return args -> {
            if (!userRepository.existsByUsernameIgnoreCase("admin")) {
                AppUser admin = new AppUser();
                admin.setUsername("admin");
                admin.setFullName("Store Manager");
                admin.setPasswordHash(passwordEncoder.encode("admin123"));
                admin.setRole(UserRole.ADMIN);
                admin.setIsActive(true);
                userRepository.save(admin);
            }

            if (!userRepository.existsByUsernameIgnoreCase("cashier")) {
                AppUser cashier = new AppUser();
                cashier.setUsername("cashier");
                cashier.setFullName("Counter Cashier");
                cashier.setPasswordHash(passwordEncoder.encode("cashier123"));
                cashier.setRole(UserRole.CASHIER);
                cashier.setIsActive(true);
                userRepository.save(cashier);
            }

            if (counterRepository.count() == 0) {
                Counter c1 = new Counter();
                c1.setCode("CTR-01");
                c1.setName("Counter #1 - Main");
                c1.setIsActive(true);
                counterRepository.save(c1);

                Counter c2 = new Counter();
                c2.setCode("CTR-02");
                c2.setName("Counter #2 - Express");
                c2.setIsActive(true);
                counterRepository.save(c2);
            }
        };
    }
}
