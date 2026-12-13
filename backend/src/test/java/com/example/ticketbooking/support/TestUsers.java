package com.example.ticketbooking.support;

import com.example.ticketbooking.user.Role;
import com.example.ticketbooking.user.User;
import org.springframework.test.util.ReflectionTestUtils;

/** Builds {@link User} objects (with an id) for unit tests that do not touch the database. */
public final class TestUsers {

    private TestUsers() {
    }

    public static User user(Long id, String email, Role role) {
        User user = new User("Test User", email, "hashed-password", role);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }
}
