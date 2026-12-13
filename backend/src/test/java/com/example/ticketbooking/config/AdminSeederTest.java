package com.example.ticketbooking.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.ticketbooking.user.Role;
import com.example.ticketbooking.user.User;
import com.example.ticketbooking.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AdminSeederTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    private AdminSeeder seeder(String name, String email, String password) {
        return new AdminSeeder(new AdminProperties(name, email, password), userRepository, passwordEncoder);
    }

    @Test
    void createsAdministratorWhenNoneExists() {
        when(userRepository.existsByEmailIgnoreCase("admin@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Admin@12345")).thenReturn("hashed");

        seeder("Administrator", "Admin@Example.com", "Admin@12345").run(null);

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getEmail()).isEqualTo("admin@example.com");
        assertThat(saved.getValue().getRole()).isEqualTo(Role.ADMIN);
        assertThat(saved.getValue().getPasswordHash()).isEqualTo("hashed");
    }

    @Test
    void doesNothingWhenAdministratorAlreadyExists() {
        when(userRepository.existsByEmailIgnoreCase("admin@example.com")).thenReturn(true);

        seeder("Administrator", "admin@example.com", "Admin@12345").run(null);

        verify(userRepository, never()).save(any());
    }

    @Test
    void doesNothingWhenEmailOrPasswordIsNotConfigured() {
        seeder("Administrator", "", "").run(null);

        verify(userRepository, never()).save(any());
    }
}
