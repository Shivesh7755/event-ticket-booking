package com.example.ticketbooking.auth;

import com.example.ticketbooking.user.UserResponse;

/** Returned by register and login: the JWT to send as "Authorization: Bearer ..." plus the user. */
public record AuthResponse(String token, UserResponse user) {
}
