package com.example.ticketbooking.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Settings under "app.jwt" in application.yml. */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(String secret, long expirationMinutes) {
}
