package com.example.ticketbooking.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.ticketbooking.support.AbstractIntegrationTest;
import com.example.ticketbooking.user.Role;
import com.example.ticketbooking.user.User;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class AuthControllerIntegrationTest extends AbstractIntegrationTest {

    private ResultActions register(Map<String, Object> body) throws Exception {
        return mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(body)));
    }

    private ResultActions login(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("email", email, "password", password))));
    }

    @Test
    void registerCreatesAccountAndReturnsToken() throws Exception {
        register(Map.of("name", "Alice", "email", "alice@example.com", "password", "Secret123"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value("alice@example.com"))
                .andExpect(jsonPath("$.user.role").value("USER"))
                .andExpect(jsonPath("$.user.password").doesNotExist())
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist());
    }

    @Test
    void passwordIsStoredAsBcryptHash() throws Exception {
        register(Map.of("name", "Alice", "email", "alice@example.com", "password", "Secret123"))
                .andExpect(status().isCreated());

        User saved = userRepository.findByEmailIgnoreCase("alice@example.com").orElseThrow();
        assertThat(saved.getPasswordHash()).isNotEqualTo("Secret123").startsWith("$2");
    }

    @Test
    void registerCannotCreateAnAdministrator() throws Exception {
        register(Map.of("name", "Mallory", "email", "mallory@example.com",
                "password", "Secret123", "role", "ADMIN"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.role").value("USER"));
    }

    @Test
    void registerRejectsDuplicateEmailEvenWithDifferentCase() throws Exception {
        createUser("alice@example.com", Role.USER);

        register(Map.of("name", "Alice 2", "email", "ALICE@example.com", "password", "Secret123"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void registerRejectsInvalidInputWithFieldErrors() throws Exception {
        register(Map.of("name", "", "email", "not-an-email", "password", "short"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void loginReturnsTokenForCorrectCredentials() throws Exception {
        createUser("alice@example.com", Role.USER);

        login("alice@example.com", PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value("alice@example.com"));
    }

    @Test
    void loginRejectsWrongPassword() throws Exception {
        createUser("alice@example.com", Role.USER);

        login("alice@example.com", "WrongPassword1")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    @Test
    void loginRejectsUnknownEmail() throws Exception {
        login("nobody@example.com", PASSWORD).andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpointsRequireAToken() throws Exception {
        mockMvc.perform(get("/api/bookings/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void invalidTokenIsRejected() throws Exception {
        mockMvc.perform(get("/api/bookings/me").header("Authorization", "Bearer not-a-real-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void validTokenGetsPastSecurity() throws Exception {
        User user = createUser("alice@example.com", Role.USER);

        // This URL does not exist, so a valid token must lead to 404 (not 401).
        mockMvc.perform(get("/api/does-not-exist").header("Authorization", bearer(user)))
                .andExpect(status().isNotFound());
    }
}
