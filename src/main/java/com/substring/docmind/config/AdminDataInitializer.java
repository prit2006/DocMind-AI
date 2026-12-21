package com.substring.docmind.config;

import com.substring.docmind.entity.Role;
import com.substring.docmind.entity.User;
import com.substring.docmind.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class AdminDataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (userRepository.findByUsername("Admin@2006").isEmpty()) {
            User admin = new User();
            admin.setUsername("Admin@2006");
            admin.setEmail("admin@docmind.ai");
            admin.setPassword(passwordEncoder.encode("Admin@2006"));
            admin.setRole(Role.ADMIN);
            userRepository.save(admin);
            log.info("Default admin user 'Admin@2006' created.");
        }
    }
}
