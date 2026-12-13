package com.example.ticketbooking.config;

import com.example.ticketbooking.user.Role;
import com.example.ticketbooking.user.User;
import com.example.ticketbooking.user.UserRepository;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Creates the first administrator when the application starts.
 *
 * <p>Registration always creates normal users (nobody can make themselves admin through the API),
 * so there must be another safe way to get an admin. The credentials come from configuration.
 */
@Component
public class AdminSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminSeeder.class);

    private final AdminProperties properties;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminSeeder(AdminProperties properties, UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.properties = properties;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!StringUtils.hasText(properties.email()) || !StringUtils.hasText(properties.password())) {
            log.info("No admin credentials configured, skipping admin seeding");
            return;
        }
        String email = properties.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            return;
        }
        String name = StringUtils.hasText(properties.name()) ? properties.name().trim() : "Administrator";
        userRepository.save(new User(name, email, passwordEncoder.encode(properties.password()), Role.ADMIN));
        log.info("Created administrator account {}", email);
    }
}
