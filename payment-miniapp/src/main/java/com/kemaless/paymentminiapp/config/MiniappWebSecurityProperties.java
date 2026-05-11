package com.kemaless.paymentminiapp.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "miniapp.web-security")
public record MiniappWebSecurityProperties(List<String> allowedOrigins, List<String> frameAncestors) {

    public MiniappWebSecurityProperties {
        allowedOrigins = allowedOrigins == null || allowedOrigins.isEmpty()
                ? List.of("http://localhost:5173", "http://localhost:8080")
                : List.copyOf(allowedOrigins);
        frameAncestors = frameAncestors == null || frameAncestors.isEmpty()
                ? List.of("'self'", "http://localhost:5173", "http://localhost:8080")
                : List.copyOf(frameAncestors);
    }
}
