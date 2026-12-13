package com.example.ticketbooking.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Settings under "app.admin": the administrator account created at startup. */
@ConfigurationProperties(prefix = "app.admin")
public record AdminProperties(String name, String email, String password) {
}
