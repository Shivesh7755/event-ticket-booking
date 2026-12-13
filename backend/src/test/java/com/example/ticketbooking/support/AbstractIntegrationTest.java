package com.example.ticketbooking.support;

import com.example.ticketbooking.security.AuthUser;
import com.example.ticketbooking.security.JwtService;
import com.example.ticketbooking.user.Role;
import com.example.ticketbooking.user.User;
import com.example.ticketbooking.user.UserRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.Statement;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Base class for integration tests. They start the real application, talk to a real MySQL
 * test database and call the API through MockMvc. The database is emptied before every test so
 * tests never depend on each other.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class AbstractIntegrationTest {

    public static final String PASSWORD = "Password123";

    @Autowired
    protected MockMvc mockMvc;
    @Autowired
    protected ObjectMapper objectMapper;
    @Autowired
    protected JdbcTemplate jdbcTemplate;
    @Autowired
    protected UserRepository userRepository;
    @Autowired
    protected PasswordEncoder passwordEncoder;
    @Autowired
    protected JwtService jwtService;

    @BeforeEach
    protected void cleanDatabase() {
        List<String> tables = jdbcTemplate.queryForList(
                "SELECT table_name AS name FROM information_schema.tables "
                        + "WHERE table_schema = DATABASE() AND table_type = 'BASE TABLE' "
                        + "AND table_name <> 'flyway_schema_history'", String.class);
        // The foreign-key switch is per connection, so everything must run on ONE connection.
        jdbcTemplate.execute((ConnectionCallback<Object>) connection -> {
            try (Statement statement = connection.createStatement()) {
                statement.execute("SET FOREIGN_KEY_CHECKS = 0");
                for (String table : tables) {
                    statement.execute("TRUNCATE TABLE `" + table + "`");
                }
                statement.execute("SET FOREIGN_KEY_CHECKS = 1");
            }
            return null;
        });
    }

    protected String json(Object value) throws JsonProcessingException {
        return objectMapper.writeValueAsString(value);
    }

    /** Saves a user directly in the database (password is {@link #PASSWORD}). */
    protected User createUser(String email, Role role) {
        return userRepository.save(new User("Test " + role, email, passwordEncoder.encode(PASSWORD), role));
    }

    /** Returns the value for an "Authorization" header for this user, e.g. "Bearer eyJ...". */
    protected String bearer(User user) {
        return "Bearer " + jwtService.generateToken(new AuthUser(user.getId(), user.getEmail(), user.getRole()));
    }
}
