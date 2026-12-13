package com.example.ticketbooking.security;

import com.example.ticketbooking.user.Role;

/** The logged-in person, rebuilt from the JWT on every request. Controllers receive it directly. */
public record AuthUser(Long id, String email, Role role) {
}
