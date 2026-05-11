package com.kemaless.kemalessbank.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "bank.platform")
public record PlatformProperties(
        boolean enabled,
        String baseUrl,
        String realmCode,
        String clientId,
        String clientSecret,
        Duration connectTimeout,
        Duration readTimeout) {

    public PlatformProperties {
        baseUrl = baseUrl == null ? "" : baseUrl.replaceAll("/$", "");
        realmCode = realmCode == null ? "" : realmCode.trim();
        connectTimeout = connectTimeout == null ? Duration.ofSeconds(5) : connectTimeout;
        readTimeout = readTimeout == null ? Duration.ofSeconds(30) : readTimeout;
    }
}
