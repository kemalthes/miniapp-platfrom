package com.kemaless.kemalessbank.config;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "bank")
public record BankSecurityProperties(Jwt jwt, Cors cors, String publicUiUrl) {

    public BankSecurityProperties {
        publicUiUrl = publicUiUrl == null || publicUiUrl.isBlank() ? "http://localhost:5173" : publicUiUrl.trim();
    }

    public record Jwt(String issuer, String secret, Duration accessTokenTtl, Duration refreshTokenTtl) {
    }

    public record Cors(List<String> allowedOrigins, List<String> allowedOriginPatterns) {

        public Cors {
            allowedOrigins = allowedOrigins == null ? List.of() : List.copyOf(allowedOrigins);
            allowedOriginPatterns =
                    allowedOriginPatterns == null ? List.of() : List.copyOf(allowedOriginPatterns);
        }
    }
}
