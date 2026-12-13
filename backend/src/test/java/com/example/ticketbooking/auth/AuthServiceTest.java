package com.example.ticketbooking.auth;

import static com.example.ticketbooking.support.ApiAssertions.assertApiException;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.ticketbooking.security.AuthUser;
import com.example.ticketbooking.security.JwtService;
import com.example.ticketbooking.user.Role;
import com.example.ticketbooking.user.User;
import com.example.ticketbooking.user.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtService jwtService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, passwordEncoder, jwtService);
    }

    @Test
    void registerCreatesNormalUserWithHashedPasswordAndReturnsToken() {
        when(userRepository.existsByEmailIgnoreCase("alice@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Secret123")).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 7L);
            return saved;
        });
        when(jwtService.generateToken(any(AuthUser.class))).thenReturn("jwt-token");

        AuthResponse response = authService.register(new RegisterRequest("  Alice ", " Alice@Example.com ", "Secret123"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getEmail()).isEqualTo("alice@example.com");
        assertThat(saved.getValue().getName()).isEqualTo("Alice");
        assertThat(saved.getValue().getPasswordHash()).isEqualTo("hashed");
        assertThat(saved.getValue().getRole()).isEqualTo(Role.USER);
        assertThat(response.token()).isEqualTo("jwt-token");
        assertThat(response.user().id()).isEqualTo(7L);
        assertThat(response.user().role()).isEqualTo(Role.USER);
    }

    @Test
    void registerRejectsEmailThatIsAlreadyUsed() {
        when(userRepository.existsByEmailIgnoreCase("alice@example.com")).thenReturn(true);

        assertApiException(
                () -> authService.register(new RegisterRequest("Alice", "alice@example.com", "Secret123")),
                HttpStatus.CONFLICT);

        verify(userRepository, never()).save(any());
    }

    @Test
    void loginReturnsTokenWhenPasswordMatches() {
        User user = new User("Alice", "alice@example.com", "hashed", Role.USER);
        ReflectionTestUtils.setField(user, "id", 3L);
        when(userRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Secret123", "hashed")).thenReturn(true);
        when(jwtService.generateToken(any(AuthUser.class))).thenReturn("jwt-token");

        AuthResponse response = authService.login(new LoginRequest("Alice@example.com", "Secret123"));

        assertThat(response.token()).isEqualTo("jwt-token");
        assertThat(response.user().email()).isEqualTo("alice@example.com");
    }

    @Test
    void loginFailsForUnknownEmail() {
        when(userRepository.findByEmailIgnoreCase("nobody@example.com")).thenReturn(Optional.empty());

        assertApiException(
                () -> authService.login(new LoginRequest("nobody@example.com", "Secret123")),
                HttpStatus.UNAUTHORIZED);
    }

    @Test
    void loginFailsForWrongPassword() {
        User user = new User("Alice", "alice@example.com", "hashed", Role.USER);
        when(userRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong-password", "hashed")).thenReturn(false);

        assertApiException(
                () -> authService.login(new LoginRequest("alice@example.com", "wrong-password")),
                HttpStatus.UNAUTHORIZED);
    }
}
