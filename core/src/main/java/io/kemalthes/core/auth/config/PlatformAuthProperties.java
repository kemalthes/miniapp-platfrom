package io.kemalthes.core.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "platform.auth")
public record PlatformAuthProperties(
        boolean bootstrapEnabled,
        String adminUsername,
        String adminPassword,
        String backendSecretKey,
        long accessTokenTtlSeconds,
        long refreshTokenTtlSeconds
) {

    public void validateBootstrapProperties() {
        requireNotBlank(adminUsername, "PLATFORM_ADMIN_USERNAME is required");
        requireNotBlank(adminPassword, "PLATFORM_ADMIN_PASSWORD is required");
        validateBackendSecretKey();
    }

    public void validateBackendSecretKey() {
        requireNotBlank(backendSecretKey, "PLATFORM_BACKEND_SECRET_KEY is required");
        if (backendSecretKey.length() < 32) {
            throw new IllegalStateException("PLATFORM_BACKEND_SECRET_KEY must be at least 32 characters");
        }
    }

    private static void requireNotBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(message);
        }
    }
}
