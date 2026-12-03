package com.repairhub.security;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param jwtSecret     HS256 secret for technician tokens, at least 32 characters
 * @param tokenLifetime how long a login token is valid
 * @param machineApiKey key the PC agent and the test bench send in the X-Api-Key header
 */
@ConfigurationProperties(prefix = "repairhub.security")
public record SecurityProperties(String jwtSecret, Duration tokenLifetime, String machineApiKey) {

    public SecurityProperties {
        if (jwtSecret == null || jwtSecret.length() < 32) {
            throw new IllegalStateException("repairhub.security.jwt-secret must have at least 32 characters");
        }
        if (machineApiKey == null || machineApiKey.isBlank()) {
            throw new IllegalStateException("repairhub.security.machine-api-key must be set");
        }
        if (tokenLifetime == null) {
            tokenLifetime = Duration.ofHours(8);
        }
    }
}
